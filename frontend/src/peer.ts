import { api, token } from "./api";

type Events = {
  local: (s: MediaStream | null) => void;
  remote: (s: MediaStream | null) => void;
  status: (s: string) => void;
  error: (s: string) => void;
  refresh: () => void;
  closed: (ended: boolean) => void;
};

// Each join owns its own media, peer and socket. Stop also covers pending permission prompts.
export function openCall(id: string, doctor: boolean, events: Events) {
  let closed = false,
    local: MediaStream | undefined,
    ws: WebSocket | undefined,
    pc: RTCPeerConnection | undefined;
  let iceServers: RTCIceServer[] = [],
    candidates: RTCIceCandidateInit[] = [];
  function disconnect() {
    const old = pc;
    pc = undefined;
    old?.close();
    candidates = [];
    events.remote(null);
  }
  function stop() {
    if (closed) return;
    closed = true;
    disconnect();
    ws?.close();
    local?.getTracks().forEach((t) => t.stop());
    events.local(null);
  }
  function fail(message: string) {
    if (closed) return;
    stop();
    events.error(message);
    events.closed(false);
  }
  function send(type: string, data: unknown) {
    if (ws?.readyState === WebSocket.OPEN)
      ws.send(JSON.stringify({ type, data }));
  }
  async function start() {
    if (!navigator.mediaDevices?.getUserMedia || !window.RTCPeerConnection) {
      fail("Use a browser with camera access on localhost or HTTPS.");
      return;
    }
    try {
      local = await navigator.mediaDevices.getUserMedia({
        audio: true,
        video: { facingMode: "user" },
      });
    } catch {
      fail(
        "Check that your camera and microphone are available, allow access in the browser and try again.",
      );
      return;
    }
    if (closed) {
      local.getTracks().forEach((t) => t.stop());
      return;
    }
    events.local(local);
    events.status("Joining the room…");
    let ticket = await api.join(id);
    if (closed) return;
    events.refresh();
    const url = new URL("/ws/signaling", location.href);
    url.protocol = location.protocol === "https:" ? "wss:" : "ws:";
    ws = new WebSocket(url);
    ws.onopen = () =>
      ws?.send(
        JSON.stringify({
          type: "JOIN",
          appointmentId: id,
          token: token(),
          roomToken: ticket.roomToken,
        }),
      );
    ws.onclose = (e) => {
      if (closed) return;
      if (e.code === 4000 && e.reason === "ENDED") {
        stop();
        events.closed(true);
        return;
      }
      fail(
        e.code === 4009
          ? "This account has already joined in another tab."
          : e.code === 4001
            ? "The appointment window has closed."
            : e.reason === "FAILED"
              ? "The doctor marked this attempt unsuccessful."
              : "Signaling disconnected. Rejoin to retry.",
      );
    };
    const waiting = () =>
      events.status("Waiting for the " + (doctor ? "patient" : "doctor") + "…");
    async function connected(peer: RTCPeerConnection) {
      // The other participant may have taken longer than the ticket lifetime to join.
      if (Date.parse(ticket.expiresAt) < Date.now() + 5000)
        ticket = await api.join(id);
      if (peer !== pc) return;
      await api.connected(id, ticket.roomToken);
      if (peer === pc) {
        events.status("Connected");
        events.refresh();
      }
    }
    async function ready() {
      disconnect();
      const peer = (pc = new RTCPeerConnection({ iceServers }));
      events.status("Connecting…");
      for (const track of local!.getTracks()) peer.addTrack(track, local!);
      peer.ontrack = (e) => {
        if (peer === pc) events.remote(e.streams[0]);
      };
      peer.onicecandidate = (e) => {
        if (e.candidate && peer === pc) send("ICE", e.candidate);
      };
      peer.onconnectionstatechange = () => {
        if (peer !== pc) return;
        switch (peer.connectionState) {
          case "connected":
            void connected(peer).catch(() => {
              if (peer === pc)
                fail("Could not confirm this consultation. Please retry.");
            });
            break;
          case "disconnected":
            events.status("Reconnecting…");
            break;
          case "failed":
            fail(
              "Media connection failed. Check the network or TURN configuration and retry.",
            );
            break;
        }
      };
      if (doctor) {
        await peer.setLocalDescription(await peer.createOffer());
        if (pc === peer) send("OFFER", peer.localDescription);
      }
    }
    // Keep SDP changes in wire order. ICE candidates can arrive before the description.
    let queue = Promise.resolve();
    ws.onmessage = (e) => {
      queue = queue
        .then(async () => {
          if (closed) return;
          const { type, data, iceServers: servers } = JSON.parse(e.data);
          if (type === "JOINED") {
            iceServers = servers;
            waiting();
            return;
          }
          if (type === "LEFT") {
            disconnect();
            waiting();
            return;
          }
          if (type === "READY") {
            await ready();
            return;
          }
          const peer = pc;
          if (!peer) return;
          if (type === "ICE") {
            if (peer.remoteDescription) await peer.addIceCandidate(data);
            else candidates.push(data);
          } else if (
            (doctor && type === "ANSWER" && data.type === "answer") ||
            (!doctor && type === "OFFER" && data.type === "offer")
          ) {
            await peer.setRemoteDescription(data);
            for (const candidate of candidates.splice(0))
              await peer.addIceCandidate(candidate);
            if (!doctor) {
              await peer.setLocalDescription(await peer.createAnswer());
              if (pc === peer) send("ANSWER", peer.localDescription);
            }
          }
        })
        .catch(() =>
          fail("Could not negotiate this video call. Please rejoin."),
        );
    };
  }
  void Promise.resolve()
    .then(() => {
      if (!closed) return start();
    })
    .catch((e) =>
      fail(e instanceof Error ? e.message : "Could not join the room."),
    );
  return {
    stop,
    renew: (access: string) => {
      if (ws?.readyState === WebSocket.OPEN)
        ws.send(JSON.stringify({ type: "REAUTH", token: access }));
    },
  };
}

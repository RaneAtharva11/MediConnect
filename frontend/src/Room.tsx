import { useState, useRef, useEffect } from "react";
import { Link, useParams, useNavigate } from "react-router-dom";
import {
  Mic,
  MicOff,
  Video,
  VideoOff,
  PhoneOff,
  ArrowLeft,
  LockKeyhole,
} from "lucide-react";
import { api, cache, identity, useData } from "./api";
import {
  active,
  Avatar,
  Brand,
  calendar,
  ErrorBox,
  Field,
  Loader,
  Modal,
  person,
  Submit,
  time,
  useAction,
  useNow,
  useUser,
  values,
} from "./ui";
import { Notes } from "./Visits";
import { openCall } from "./peer";

function Player({
  stream,
  local = false,
}: {
  stream: MediaStream;
  local?: boolean;
}) {
  const ref = useRef<HTMLVideoElement>(null),
    [blocked, set] = useState(false);
  function play() {
    void ref.current
      ?.play()
      .then(() => set(false))
      .catch(() => set(true));
  }
  useEffect(() => {
    const video = ref.current!;
    video.srcObject = stream;
    play();
    return () => {
      video.srcObject = null;
    };
  }, [stream]);
  return (
    <>
      <video
        ref={ref}
        aria-label={local ? "Your camera" : "Remote video"}
        autoPlay
        playsInline
        muted={local}
      />
      {blocked && (
        <button className="play" onClick={play}>
          Play video & audio
        </button>
      )}
    </>
  );
}
export function Room() {
  const id = useParams().id!;
  return <Meeting key={id} id={id} />;
}
function Meeting({ id }: { id: string }) {
  const { role, me, notify } = useUser(),
    doctor = role === "doctor",
    navigate = useNavigate(),
    back = "/" + role + "/appointments/" + id;
  const now = useNow(1000),
    auth = identity();
  const call = useRef<ReturnType<typeof openCall> | null>(null);
  const [local, setLocal] = useState<MediaStream | null>(null),
    [remote, setRemote] = useState<MediaStream | null>(null);
  const [status, setStatus] = useState(""),
    [mic, mute] = useState(true),
    [cam, show] = useState(true),
    [closing, confirm] = useState(false);
  const { run, error, setError, busy } = useAction();
  const visit = useData(["visit", id], () => api.visit(id));
  const session = useData(
    ["session", id],
    () => api.session(id),
    !!visit.data,
    4000,
  );
  const v = visit.data,
    state = session.data?.status,
    started = session.data?.startedAt;
  const elapsed = started
    ? Math.max(0, Math.floor((now - Date.parse(started)) / 1000))
    : 0;
  function done() {
    call.current?.stop();
    void cache.invalidateQueries();
    navigate(back, { replace: true });
  }
  useEffect(() => {
    function leave() {
      call.current?.stop();
      call.current = null;
      setStatus("");
    }
    window.addEventListener("pagehide", leave);
    return () => {
      window.removeEventListener("pagehide", leave);
      leave();
    };
  }, []);
  useEffect(() => {
    if (state === "ENDED") done();
  }, [state]);
  if (!v)
    return (
      <div className="screen">
        {visit.error ? (
          <>
            <ErrorBox error={visit.error} />
            <Link to={"/" + role + "/appointments"}>Appointments</Link>
          </>
        ) : (
          <Loader />
        )}
      </div>
    );
  const available = active(v, now),
    name = person(v, role),
    online = state === "ACTIVE",
    connected = status === "Connected";
  function join() {
    if (call.current) return;
    mute(true);
    show(true);
    setStatus("Allow camera and microphone access");
    setError("");
    call.current = openCall(id, doctor, {
      local: setLocal,
      remote: setRemote,
      status: setStatus,
      error: setError,
      refresh: () => {
        void session.refetch();
      },
      closed: (ended) => {
        call.current = null;
        setStatus("");
        if (ended) done();
        else void session.refetch();
      },
    });
  }
  function end(failed: boolean) {
    void run(async () => {
      await api.end(id, failed);
      notify(failed ? "Attempt closed" : "Consultation completed");
      done();
    });
  }
  return (
    <div className="room">
      <div className="between">
        <Brand />
        <Link to={back}>
          <ArrowLeft /> Appointment
        </Link>
      </div>
      <div className="between mt-5 mb-4">
        <div>
          <h1>{name}</h1>
          <p>
            {calendar(v.startAt)} · {time(v.startAt)} – {time(v.endAt)}
          </p>
        </div>
        <span className="duration">
          <LockKeyhole size={16} />
          {online
            ? Math.floor(elapsed / 60) +
              ":" +
              String(elapsed % 60).padStart(2, "0")
            : "Private room"}
        </span>
      </div>
      {auth && auth.expires - now < 120000 && (
        <form
          className="actions renew"
          onSubmit={(e) => {
            const b = values(e);
            void run(async () => {
              const r = await api.login(me.email, b.password);
              if (identity(r.accessToken)?.id !== auth.id)
                throw new Error("Check your sign-in details.");
              sessionStorage.setItem("mc.access", r.accessToken);
              call.current?.renew(r.accessToken);
              notify("Sign-in extended");
            }, false);
          }}
        >
          <span>
            Sign-in expires in {Math.ceil((auth.expires - now) / 1000)}s. Enter
            your password to stay.
          </span>
          <Field
            label="Password"
            name="password"
            type="password"
            required
            autoComplete="current-password"
          />
          <Submit busy={busy}>Stay signed in</Submit>
        </form>
      )}
      {!closing && <ErrorBox error={error || session.error} />}
      <div className="meeting">
        <div className="callBody">
          <div className="stage">
            {remote ? (
              <Player stream={remote} />
            ) : (
              <div className="waiting">
                <Avatar name={name} />
                <h2>
                  {status ||
                    (available
                      ? "Ready to join?"
                      : "Outside the appointment window")}
                </h2>
                {!status && available && (
                  <>
                    <p>
                      Allow access to your microphone and camera when prompted.
                    </p>
                    <button onClick={join}>
                      <Video />
                      Join call
                    </button>
                  </>
                )}
              </div>
            )}
            <span className={"live " + (connected ? "on" : "")}>
              {status || "Preview"}
            </span>
            {local && (
              <div className="self">
                <Player stream={local} local />
                <small>You</small>
              </div>
            )}
          </div>
          <div className="controls">
            {local && (
              <>
                <button
                  aria-label={mic ? "Mute microphone" : "Unmute microphone"}
                  className={mic ? "" : "off"}
                  onClick={() => {
                    local.getAudioTracks().forEach((t) => (t.enabled = !mic));
                    mute(!mic);
                  }}
                >
                  {mic ? <Mic /> : <MicOff />}
                </button>
                <button
                  aria-label={cam ? "Turn camera off" : "Turn camera on"}
                  className={cam ? "" : "off"}
                  onClick={() => {
                    local.getVideoTracks().forEach((t) => (t.enabled = !cam));
                    show(!cam);
                  }}
                >
                  {cam ? <Video /> : <VideoOff />}
                </button>
              </>
            )}
            <button onClick={done}>Leave</button>
            {doctor && (online || state === "WAITING") && (
              <button className="hang" onClick={() => confirm(true)}>
                <PhoneOff /> End call
              </button>
            )}
          </div>
        </div>
        {doctor && (
          <section className="notes panel">
            <h2 className="mb-4">Consultation notes</h2>
            {online ? (
              <Notes id={id} editable completed={false} />
            ) : (
              <p>
                You can save private notes once both participants connect. Share
                them after completing the visit.
              </p>
            )}
          </section>
        )}
      </div>
      {closing && (
        <Modal heading="End consultation?" close={() => confirm(false)}>
          <div className="stack">
            <p>
              Save any draft notes before leaving. Complete only if the
              consultation took place. A failed attempt can be retried during
              the appointment.
            </p>
            <ErrorBox error={error} />
            {online && (
              <button disabled={busy} onClick={() => end(false)}>
                Complete appointment
              </button>
            )}
            <button
              disabled={busy}
              className="outline danger"
              onClick={() => end(true)}
            >
              Mark attempt failed
            </button>
          </div>
        </Modal>
      )}
    </div>
  );
}

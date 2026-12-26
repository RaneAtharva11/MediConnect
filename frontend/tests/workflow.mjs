import { chromium } from "playwright-core";
import { createServer } from "vite";
import { execFileSync } from "node:child_process";
import { randomUUID } from "node:crypto";
import { createServer as createSocketServer } from "node:net";
import { once } from "node:events";
import { fileURLToPath } from "node:url";
import assert from "node:assert/strict";

const env = process.env;
assert(
  env.PGHOST === "127.0.0.1" &&
    env.PGPORT === "55492" &&
    env.MEDICONNECT_BACKEND === "http://127.0.0.1:18081" &&
    env.CORS_ALLOWED_ORIGINS === "http://127.0.0.1:15173",
  "Run tests/local.ps1 to create an isolated database first.",
);
process.chdir(fileURLToPath(new URL("..", import.meta.url)));
const sql = (q) =>
  execFileSync(
    env.PSQL,
    ["-X", "-w", "-At", "-v", "ON_ERROR_STOP=1", "-c", q],
    { encoding: "utf8" },
  ).trim();
const base = env.CORS_ALLOWED_ORIGINS;
const vite = await createServer({
  server: { host: "127.0.0.1", port: 15173, strictPort: true },
});
const licence = "TEST-" + randomUUID(),
  password = randomUUID(),
  pages = [],
  faults = [],
  routes = new Set();
let browser, resetToken;
const patientEmail = "patient" + randomUUID() + "@example.test";
// Minimal loopback test inbox. Accept a single plain-text message, with no disk or external delivery.
const inbox = createSocketServer((socket) => {
  let buffer = "",
    message = false;
  socket.setEncoding("utf8");
  socket.write("220 localhost\r\n");
  socket.on("data", (chunk) => {
    buffer += chunk;
    while (buffer.includes("\r\n")) {
      const line = buffer.slice(0, buffer.indexOf("\r\n"));
      buffer = buffer.slice(line.length + 2);
      if (message && line !== ".") {
        const match = line.match(/#token=([A-Za-z0-9_-]+)/);
        if (match) resetToken = match[1];
        continue;
      }
      message = line === "DATA";
      if (line === "QUIT") return socket.end("221 Bye\r\n");
      socket.write(message ? "354 Send message\r\n" : "250 OK\r\n");
    }
  });
});
const shot = (p, name) =>
  p.screenshot({ path: "../target/" + name + ".png", fullPage: true });
const click = (p, name) => p.getByRole("button", { name, exact: true }).click();
const link = (p, name) =>
  p.getByRole("link", { name, exact: true }).first().click();
const fill = async (p, b) => {
  for (const [name, value] of Object.entries(b))
    await p.locator('[name="' + name + '"]').fill(value);
};
const seen = (p, t) => p.getByText(t, { exact: true }).first().waitFor();
async function create(role) {
  const p = await browser.newPage({ viewport: { width: 1366, height: 900 } });
  pages.push(p);
  p.setDefaultTimeout(12000);
  p.on("pageerror", (e) => faults.push(e.message));
  p.on("response", (res) => {
    const path = new URL(res.url()).pathname;
    if (!path.startsWith("/api/v1/")) return;
    const key =
      res.request().method() + " " + path.replace(/[a-f0-9-]{36}/gi, ":id");
    if (res.ok()) routes.add(key);
    else if (!(
      res.request().method() === "GET" &&
      res.status() === 404 &&
      /\/(consultation|prescription|notes)$/.test(path)
    ))
      faults.push("HTTP " + res.status() + " " + key);
  });
  p.on("dialog", (dialog) => dialog.accept());
  const doctor = role === "doctor",
    email = doctor ? "doctor" + randomUUID() + "@example.test" : patientEmail;
  await p.goto(base + "/login");
  if (doctor) await shot(p, "signin");
  await link(p, "Create account");
  if (doctor) await click(p, "Doctor");
  await fill(p, {
    fullName: doctor ? "Priya Mehta" : "Arya Shah",
    email,
    password,
    confirm: password,
  });
  if (doctor)
    await fill(p, {
      licenseNumber: licence,
      qualification: "MBBS",
      experienceYears: "8",
      consultationFee: "500",
    });
  await p.getByRole("checkbox").check();
  await click(p, "Create account");
  await p.waitForURL("**/" + role + "/profile");
  await seen(p, "My profile");
  return p;
}
function waitResponse(p, path, method = "POST") {
  return p.waitForResponse(
    (r) =>
      r.request().method() === method &&
      new URL(r.url()).pathname.endsWith(path) &&
      r.ok(),
  );
}
async function submit(p, name, path, method) {
  const [r] = await Promise.all([
    waitResponse(p, path, method),
    click(p, name),
  ]);
  return r;
}
async function addSlot(d, start, end) {
  await click(d, "Add slot");
  const date = await d.evaluate(() => {
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    return [
      tomorrow.getFullYear(),
      String(tomorrow.getMonth() + 1).padStart(2, "0"),
      String(tomorrow.getDate()).padStart(2, "0"),
    ].join("-");
  });
  await fill(d, { date, start, end });
  await submit(d, "Save slot", "/me/slots");
  await d.locator("dialog").waitFor({ state: "hidden" });
}
async function book(p) {
  await p.goto(base + "/patient/doctors");
  await p.locator("input[name=name]").fill("Priya");
  await click(p, "Search");
  await p
    .locator(".doctorCard")
    .filter({ hasText: "Priya Mehta" })
    .getByRole("link")
    .click();
  await p.locator(".wrap button").first().click();
  await fill(p, { reason: "Fictional test appointment" });
  const result = await submit(p, "Confirm booking", "/appointments");
  const id = (await result.json()).appointmentId;
  await p.waitForURL("**/appointments/" + id);
  return id;
}
async function upload(p, filename) {
  await click(p, "Upload document");
  const sample = await p
    .locator(".brand img")
    .first()
    .screenshot({ type: "png" });
  await p
    .locator("input[type=file]")
    .setInputFiles({ name: filename, mimeType: "image/png", buffer: sample });
  await submit(p, "Upload file", "/documents");
  await seen(p, filename);
}
async function waitMedia(p) {
  await p.waitForFunction(() => {
    const video = document.querySelector('video[aria-label="Remote video"]');
    return (
      video?.videoWidth > 0 &&
      video.currentTime > 0 &&
      ["audio", "video"].every((kind) =>
        video.srcObject
          .getTracks()
          .some((t) => t.kind === kind && t.readyState === "live" && !t.muted),
      )
    );
  });
  await seen(p, "Connected");
}
async function denied(p, id) {
  const code = await p.evaluate(async (id) => {
    const ws = new WebSocket("ws://" + location.host + "/ws/signaling");
    ws.onopen = () =>
      ws.send(
        JSON.stringify({
          type: "JOIN",
          appointmentId: id,
          token: sessionStorage.getItem("mc.access"),
          roomToken: "invalid",
        }),
      );
    return new Promise((resolve) => {
      ws.onclose = (e) => resolve(e.code);
      setTimeout(() => {
        ws.close();
        resolve(0);
      }, 5000);
    });
  }, id);
  assert.equal(code, 1008);
}
try {
  inbox.listen(12525, "127.0.0.1");
  await once(inbox, "listening");
  await vite.listen();
  browser = await chromium.launch({
    executablePath:
      env.CHROME_PATH ||
      "C:/Program Files/Google/Chrome/Application/chrome.exe",
    headless: true,
    args: [
      "--use-fake-ui-for-media-stream",
      "--use-fake-device-for-media-stream",
      "--autoplay-policy=no-user-gesture-required",
    ],
  });
  const d = await create("doctor"),
    p = await create("patient");
  console.log("Registered two accounts");
  sql(
    "update doctor_profiles set verification_status='VERIFIED' where license_number='" +
      licence +
      "'",
  );
  sql(
    "insert into specializations (id,name) values (gen_random_uuid(),'Test specialty') on conflict do nothing",
  );
  await d.reload();
  await fill(d, { bio: "Fictional doctor profile" });
  await submit(d, "Save changes", "/me/profile", "PATCH");
  await click(d, "Test specialty");
  await d
    .locator("button[aria-pressed=true]")
    .filter({ hasText: "Test specialty" })
    .waitFor();
  await click(d, "Test specialty");
  await d
    .locator("button[aria-pressed=false]")
    .filter({ hasText: "Test specialty" })
    .waitFor();
  await fill(p, { bloodGroup: "O+" });
  await submit(p, "Save changes", "/patients/me", "PATCH");
  await click(p, "Add allergy");
  await fill(p, { allergen: "Example" });
  await submit(p, "Save allergy", "/allergies");
  await click(p, "Edit allergy");
  await fill(p, { allergen: "Sample" });
  await click(p, "Save allergy");
  await seen(p, "Sample");
  await click(p, "Delete allergy");
  await p.getByText("Sample", { exact: true }).waitFor({ state: "hidden" });
  await link(d, "Availability");
  await addSlot(d, "09:00", "09:30");
  await click(d, "Block");
  await click(d, "Unblock");
  await click(d, "Delete slot");
  await seen(d, "No slots on this date");
  await addSlot(d, "10:00", "10:30");
  console.log("Profiles, specialties, allergies and availability passed");
  const id = await book(p);
  await upload(p, "patient.png");
  await p.getByText("patient.png", { exact: true }).click();
  await p.locator("img.preview").waitFor();
  const [download] = await Promise.all([
    p.waitForEvent("download"),
    click(p, "Download"),
  ]);
  assert.equal(download.suggestedFilename(), "patient.png");
  await click(p, "Close");
  await d.goto(base + "/doctor/appointments/" + id);
  await seen(d, "patient.png");
  await upload(d, "doctor.png");
  await link(p, "Dashboard");
  await seen(p, "View appointment");
  await seen(p, "doctor.png");
  await seen(p, "patient.png");
  await p.locator(".toast").waitFor({ state: "hidden" });
  await shot(p, "dashboard");
  await p.setViewportSize({ width: 390, height: 844 });
  await shot(p, "small-dashboard");
  assert(
    await p.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
  );
  await p.setViewportSize({ width: 1366, height: 900 });
  console.log("Booking, shared files, download and dashboards passed");
  function move(id, range) {
    assert.match(id, /^[0-9a-f-]{36}$/);
    sql(
      "update doctor_slots s set " +
        range +
        " from appointments a,doctor_profiles d where a.slot_id=s.id and d.id=s.doctor_id and a.id=" +
        "'" +
        id +
        "' and d.license_number='" +
        licence +
        "'",
    );
  }
  move(
    id,
    "start_at=now()-interval '1 minute', end_at=now()+interval '20 minutes'",
  );
  for (const [role, page] of [
    ["doctor", d],
    ["patient", p],
  ]) {
    await page.goto(base + "/" + role + "/appointments/" + id);
    await link(page, "Join consultation");
    await click(page, "Join call");
    if (role === "doctor") {
      await seen(d, "Waiting for the patient…");
      await denied(d, id);
    }
  }
  await Promise.all([waitMedia(d), waitMedia(p)]);
  await d.locator("input[name=diagnosis]").waitFor();
  await shot(d, "call");
  await click(p, "Mute microphone");
  await click(p, "Turn camera off");
  assert(
    await p.evaluate(() =>
      document
        .querySelector(".self video")
        .srcObject.getTracks()
        .every((t) => !t.enabled),
    ),
  );
  await click(p, "Unmute microphone");
  await click(p, "Turn camera on");
  await p.evaluate(() => {
    window.testStream = document.querySelector(".self video").srcObject;
  });
  await click(p, "Leave");
  await seen(d, "Waiting for the patient…");
  assert(
    await p.evaluate(() =>
      window.testStream.getTracks().every((t) => t.readyState === "ended"),
    ),
  );
  await link(p, "Rejoin consultation");
  await click(p, "Join call");
  await Promise.all([waitMedia(d), waitMedia(p)]);
  console.log(
    "Bidirectional media, invalid ticket rejection, mute, camera, leave and rejoin passed",
  );
  await fill(d, { diagnosis: "Fictional observation" });
  await submit(d, "Save draft", "/notes");
  await click(d, "End call");
  await click(d, "Complete appointment");
  await d.waitForURL("**/appointments/" + id);
  await p.waitForURL("**/appointments/" + id);
  await seen(d, "Finalize & share");
  await seen(p, "No notes available yet.");
  await click(d, "Finalize & share");
  await submit(d, "Confirm sharing", "/notes");
  await p.reload();
  await seen(p, "Fictional observation");
  await link(d, "Prescription");
  await submit(d, "Create draft", "/prescriptions");
  await click(d, "Add medicine");
  await fill(d, {
    medicineName: "Fictional item",
    dosage: "Test",
    frequency: "Test",
    duration: "Test",
  });
  await submit(d, "Save medicine", "/items");
  await d.reload();
  await click(d, "Edit");
  await fill(d, { medicineName: "Edited fictional item" });
  await click(d, "Save medicine");
  await d
    .getByText(/Edited fictional item/)
    .first()
    .waitFor();
  await click(d, "Issue prescription");
  await submit(d, "Confirm issue", "/issue");
  await link(p, "Prescriptions");
  await p.locator(".row").first().click();
  await p
    .getByText(/Edited fictional item/)
    .first()
    .waitFor();
  await link(p, "Open notifications");
  await p.getByRole("button", { name: "Mark as read" }).first().click();
  await p.locator(".alertRow:not(.unread)").first().waitFor();
  console.log("Notes, prescription draft, edit, issue, read and alerts passed");
  await link(d, "Availability");
  await addSlot(d, "11:00", "11:30");
  await book(p);
  await click(p, "Cancel appointment");
  await fill(p, { reason: "Test cancellation" });
  await submit(p, "Confirm", "/cancel");
  for (const [time, outcome, button, range] of [
    [
      "12",
      "complete",
      "Mark completed",
      "start_at=now()-interval '2 hours',end_at=now()-interval '90 minutes'",
    ],
    [
      "13",
      "no-show",
      "Mark no-show",
      "start_at=now()-interval '3 hours',end_at=now()-interval '150 minutes'",
    ],
  ]) {
    await addSlot(d, time + ":00", time + ":30");
    const next = await book(p);
    move(next, range);
    await d.goto(base + "/doctor/appointments/" + next);
    await click(d, button);
    await submit(d, "Confirm", "/" + outcome);
    await link(d, "Availability");
  }
  await submit(p, "Sign out", "/auth/logout");
  await seen(p, "Welcome back");
  await link(p, "Forgot password?");
  await fill(p, { email: patientEmail });
  await submit(p, "Send reset link", "/auth/forgot-password");
  await seen(p, "Check your inbox");
  assert(resetToken, "No reset link received by the local inbox");
  await p.goto(base + "/reset-password#token=" + resetToken);
  const replacement = randomUUID();
  await fill(p, { password: replacement, confirm: replacement });
  await submit(p, "Update password", "/auth/reset-password");
  await link(p, "Return to sign in");
  await fill(p, { email: patientEmail, password: replacement });
  await click(p, "Sign in");
  await p.waitForURL("**/patient/dashboard");
  assert.deepEqual(faults, []);
  assert.equal(routes.size, 55, "Expected all 55 method and path combinations");
  console.log(
    "Passed browser workflow with " +
      routes.size +
      " distinct successful REST operations",
  );
} catch (err) {
  console.error(faults);
  for (const [i, p] of pages.entries()) {
    console.error(
      new URL(p.url()).pathname,
      await p.locator("[role=alert]").allTextContents(),
    );
    await shot(p, "browser-error-" + i).catch(() => {});
  }
  throw err;
} finally {
  inbox.close();
  await browser?.close();
  await vite.close();
}

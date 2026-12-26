import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  ArrowRight,
  CalendarPlus,
  ChevronRight,
  Users,
  Video,
} from "lucide-react";
import { api, cache, useData, type Visit } from "./api";
import {
  active,
  Avatar,
  calendar,
  Empty,
  ErrorBox,
  Field,
  Header,
  Loader,
  Modal,
  Panel,
  person,
  Submit,
  Tag,
  time,
  useAction,
  useNow,
  useUser,
  useVisits,
  values,
} from "./ui";
import { Documents } from "./Documents";

export function VisitRow({ v }: { v: Visit }) {
  const { role } = useUser(),
    name = person(v, role);
  return (
    <Link className="row" to={"/" + role + "/appointments/" + v.appointmentId}>
      <Avatar name={name} />
      <div className="grow">
        <strong>{name}</strong>
        <p>
          {calendar(v.startAt)} · {time(v.startAt)} – {time(v.endAt)}
        </p>
      </div>
      <Tag status={active(v) ? "IN_PROGRESS" : v.status} />
      <ChevronRight size={17} />
    </Link>
  );
}
export function Appointments() {
  const { role } = useUser(),
    visits = useVisits(),
    now = useNow();
  const [tab, set] = useState("Upcoming");
  const list = (visits.data || [])
    .filter(
      (v) =>
        tab === "All" ||
        (tab === "Upcoming") ===
          (v.status === "CONFIRMED" && Date.parse(v.endAt) > now),
    )
    .sort(
      (a, b) =>
        (Date.parse(a.startAt) - Date.parse(b.startAt)) *
        (tab === "Upcoming" ? 1 : -1),
    );
  return (
    <>
      <Header
        heading="Appointments"
        sub="All times are shown in your local time zone."
      >
        {role === "patient" && (
          <Link className="btn" to="/patient/doctors">
            <CalendarPlus />
            Book appointment
          </Link>
        )}
      </Header>
      <Panel>
        <div className="tabs">
          {["Upcoming", "Past & cancelled", "All"].map((t) => (
            <button key={t} aria-pressed={tab === t} onClick={() => set(t)}>
              {t}
            </button>
          ))}
        </div>
        <ErrorBox error={visits.error} />
        {visits.isLoading ? (
          <Loader />
        ) : list.length ? (
          list.map((v) => <VisitRow key={v.appointmentId} v={v} />)
        ) : (
          <Empty>No appointments in this view</Empty>
        )}
      </Panel>
    </>
  );
}
export function Patients() {
  const visits = useVisits(),
    [q, set] = useState("");
  const people = new Map(visits.data?.map((v) => [v.patientId, v.patientName]));
  const list = [...people].filter(([, name]) =>
    name.toLowerCase().includes(q.trim().toLowerCase()),
  );
  return (
    <>
      <Header
        heading="My patients"
        sub="Patients from your appointment history."
      />
      <Panel>
        <input
          aria-label="Find patient"
          placeholder="Search by name"
          value={q}
          onChange={(e) => set(e.target.value)}
        />
        <ErrorBox error={visits.error} />
        {visits.isLoading ? (
          <Loader />
        ) : list.length ? (
          list.map(([id, name]) => (
            <Link to={id} className="row" key={id}>
              <Avatar name={name} />
              <strong className="grow">{name}</strong>
              <ChevronRight />
            </Link>
          ))
        ) : (
          <Empty icon={Users}>No patients found</Empty>
        )}
      </Panel>
    </>
  );
}
export function PatientDetails() {
  const { id } = useParams(),
    visits = useVisits(),
    list = visits.data?.filter((v) => v.patientId === id);
  return (
    <>
      <Header
        heading={list?.[0]?.patientName || "Patient"}
        back="/doctor/patients"
      />
      <Panel heading="Appointment history">
        <ErrorBox error={visits.error} />
        {visits.isLoading ? (
          <Loader />
        ) : list?.length ? (
          list.map((v) => <VisitRow key={v.appointmentId} v={v} />)
        ) : (
          <Empty>No shared appointments</Empty>
        )}
      </Panel>
    </>
  );
}

export function Notes({
  id,
  editable,
  completed,
}: {
  id: string;
  editable: boolean;
  completed: boolean;
}) {
  const note = useData(
      ["note", id],
      () => api.note(id),
      true,
      editable ? undefined : 15000,
    ),
    { notify } = useUser(),
    { busy, error, run } = useAction();
  const n = note.data;
  const [share, confirm] = useState<Record<string, string> | null>(null);
  function save(b: Record<string, string>, finalizeAndShare = false) {
    void run(async () => {
      const updated = await api.writeNote(id, {
        ...b,
        followUpDate: b.followUpDate || null,
        finalizeAndShare,
      });
      cache.setQueryData(["note", id], updated);
      confirm(null);
      notify(finalizeAndShare ? "Notes shared with patient" : "Draft saved");
    });
  }
  if (note.isLoading) return <Loader />;
  if (note.error) return <ErrorBox error={note.error} />;
  if (!editable || n?.finalizedAt)
    return n ? (
      <div className="stack">
        {n.finalizedAt && <Tag status="SHARED" />}
        {[
          ["Diagnosis", n.diagnosis],
          ["Symptoms", n.symptoms],
          ["Treatment plan", n.treatmentPlan],
          ["Follow-up", n.followUpDate],
        ].map(([k, v]) =>
          v ? (
            <div key={k}>
              <strong>{k}</strong>
              <p className="whitespace-pre-wrap">{v}</p>
            </div>
          ) : null,
        )}
      </div>
    ) : (
      <p>No notes available yet.</p>
    );
  return (
    <form
      className="stack"
      onSubmit={(e) => {
        const b = values(e);
        if (
          (e.nativeEvent as SubmitEvent).submitter?.getAttribute("value") ===
          "share"
        )
          confirm(b);
        else save(b);
      }}
    >
      <Field
        label="Diagnosis"
        name="diagnosis"
        required
        maxLength={10000}
        initial={n?.diagnosis}
      />
      <Field
        label="Symptoms"
        name="symptoms"
        type="area"
        maxLength={10000}
        initial={n?.symptoms}
      />
      <Field
        label="Treatment plan"
        name="treatmentPlan"
        type="area"
        maxLength={10000}
        initial={n?.treatmentPlan}
      />
      <Field
        label="Follow-up date"
        type="date"
        name="followUpDate"
        initial={n?.followUpDate}
      />
      <div className="actions">
        <Submit busy={busy}>Save draft</Submit>
        {completed && (
          <button className="outline" value="share" disabled={busy}>
            Finalize & share
          </button>
        )}
      </div>
      <p>Drafts are private. Save before leaving this page.</p>
      {!share && <ErrorBox error={error} />}
      {share && (
        <Modal heading="Share notes with patient?" close={() => confirm(null)}>
          <p className="mb-4">Shared notes cannot be edited.</p>
          <ErrorBox error={error} />
          <button
            type="button"
            disabled={busy}
            onClick={() => save(share, true)}
          >
            Confirm sharing
          </button>
        </Modal>
      )}
    </form>
  );
}

const labels = {
  cancel: "Cancel appointment",
  complete: "Mark completed",
  "no-show": "Mark no-show",
};
export function VisitDetails() {
  const id = useParams().id!,
    { role, notify } = useUser(),
    now = useNow(5000),
    doctor = role === "doctor";
  const visit = useData(["visit", id], () => api.visit(id), true, 30000);
  const session = useData(
    ["session", id],
    () => api.session(id),
    !!visit.data,
    15000,
  );
  const [action, set] = useState<keyof typeof labels | null>(null),
    { busy, error, run, setError } = useAction();
  const v = visit.data,
    base = "/" + role + "/";
  if (!v) return visit.error ? <ErrorBox error={visit.error} /> : <Loader />;
  const current = active(v, now),
    next = Date.parse(v.startAt) > now,
    completed = v.status === "COMPLETED",
    confirmed = v.status === "CONFIRMED",
    state = session.data?.status;
  const open = state === "ACTIVE" || state === "WAITING";
  return (
    <>
      <Header heading="Appointment details" back={base + "appointments"}>
        <Tag status={v.status} />
      </Header>
      <div className="stack">
        <Panel>
          <div className="row">
            <Avatar name={person(v, role)} />
            <div className="grow">
              <h2>{person(v, role)}</h2>
              <p>
                {calendar(v.startAt)} · {time(v.startAt)} – {time(v.endAt)}
              </p>
            </div>
            {state && <Tag status={state} />}
          </div>
          {v.reason && <p className="my-3">Reason · {v.reason}</p>}
          {v.cancellationReason && <p>Cancellation · {v.cancellationReason}</p>}
          {confirmed && next && (
            <p className="my-3">Video opens at the appointment start time.</p>
          )}
          <ErrorBox error={session.error} />
          <div className="actions mt-4">
            {current && (
              <Link className="btn" to={base + "consultation/" + id}>
                <Video />
                {state === "ACTIVE" ? "Rejoin" : "Join"} consultation
              </Link>
            )}
            {!doctor && confirmed && next && (
              <button className="danger outline" onClick={() => set("cancel")}>
                {labels.cancel}
              </button>
            )}
            {doctor && confirmed && !next && session.data === null && (
              <>
                <button className="outline" onClick={() => set("complete")}>
                  {labels.complete}
                </button>
                {!current && (
                  <button className="outline" onClick={() => set("no-show")}>
                    {labels["no-show"]}
                  </button>
                )}
              </>
            )}
            {doctor && open && !current && (
              <Link to={base + "consultation/" + id}>
                Close consultation <ArrowRight />
              </Link>
            )}
            {(completed || (current && doctor)) && (
              <Link
                className="btn outline"
                to={base + "prescriptions?visit=" + id}
              >
                Prescription <ArrowRight />
              </Link>
            )}
          </div>
        </Panel>
        {(completed || state === "ACTIVE") && (
          <Panel heading="Consultation notes">
            <Notes
              key={id}
              id={id}
              editable={doctor && (state === "ACTIVE" || state === "ENDED")}
              completed={completed}
            />
          </Panel>
        )}
        {(completed || confirmed) && <Documents key={id} visit={v} />}
      </div>
      {action && (
        <Modal
          heading={labels[action] + "?"}
          close={() => {
            set(null);
            setError("");
          }}
        >
          <form
            className="stack"
            onSubmit={(e) => {
              const b = values(e);
              void run(async () => {
                await api.transition(id, action, b.reason?.trim() || undefined);
                // A no-show or cancellation ends file access. Refresh the visit before dependent views.
                await cache.invalidateQueries({ refetchType: "none" });
                await visit.refetch();
                void cache.invalidateQueries({ queryKey: ["count"] });
                set(null);
                notify("Appointment updated");
              }, false);
            }}
          >
            <p>
              This change is permanent.{" "}
              {action === "complete" &&
                "Only confirm if this visit took place outside the video room."}
            </p>
            {action === "cancel" && (
              <Field
                label="Cancellation reason"
                type="area"
                name="reason"
                required
              />
            )}
            <ErrorBox error={error} />
            <Submit busy={busy}>Confirm</Submit>
          </form>
        </Modal>
      )}
    </>
  );
}

import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ChevronRight, ClipboardList, Plus, Printer } from "lucide-react";
import { api, cache, useData, type Item, type Rx, type Visit } from "./api";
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

export function Prescriptions() {
  const { role } = useUser(),
    doctor = role === "doctor",
    visits = useVisits(),
    now = useNow();
  const [params] = useSearchParams(),
    id = params.get("visit"),
    rx = params.get("rx");
  const history = useData(["prescriptions"], api.prescriptions, !doctor, 30000);
  const list = (visits.data || []).filter(
    (v) => v.status === "COMPLETED" || active(v, now),
  );
  const selected = list.find((v) => v.appointmentId === id);
  const issued = rx || history.data?.find((r) => r.appointmentId === id)?.id;
  const back = "/" + role + "/prescriptions";
  if (visits.isLoading || history.isLoading) return <Loader />;
  if (visits.error || history.error)
    return <ErrorBox error={visits.error || history.error} />;
  if (!doctor && issued)
    return <ReadRx key={issued} id={issued} visits={list} />;
  if (id)
    return (
      <>
        <Header
          heading="Prescription"
          back={back}
          sub={
            selected &&
            person(selected, role) + " · " + calendar(selected.startAt)
          }
        />
        {doctor && selected ? (
          <Editor key={id} visit={selected} />
        ) : (
          <Empty icon={ClipboardList}>
            No prescription available for this appointment.
          </Empty>
        )}
      </>
    );
  return (
    <>
      <Header
        heading="Prescriptions"
        sub={
          doctor
            ? "Choose a current or completed appointment."
            : "Prescriptions issued by your doctors."
        }
      />
      <Panel>
        {doctor ? (
          list.length ? (
            list.map((v) => (
              <Link
                className="row"
                to={"?visit=" + v.appointmentId}
                key={v.appointmentId}
              >
                <Avatar name={v.patientName} />
                <div className="grow">
                  <strong>{v.patientName}</strong>
                  <p>
                    {calendar(v.startAt)} · {time(v.startAt)}
                  </p>
                </div>
                <Tag status={v.status} />
                <ChevronRight />
              </Link>
            ))
          ) : (
            <Empty>No eligible appointments yet</Empty>
          )
        ) : history.data?.length ? (
          history.data.map((r) => {
            const visit = list.find((v) => v.appointmentId === r.appointmentId);
            return (
              <Link className="row" to={"?rx=" + r.id} key={r.id}>
                <span className="icon">
                  <ClipboardList />
                </span>
                <div className="grow">
                  <strong>
                    {visit ? person(visit, role) : "Prescription"}
                  </strong>
                  <p>
                    {r.issuedAt && calendar(r.issuedAt)} · {r.items.length}{" "}
                    items
                  </p>
                </div>
                <ChevronRight />
              </Link>
            );
          })
        ) : (
          <Empty icon={ClipboardList}>No prescriptions yet</Empty>
        )}
      </Panel>
    </>
  );
}
function ReadRx({ id, visits }: { id: string; visits: Visit[] }) {
  const query = useData(["rx", id], () => api.prescription(id)),
    rx = query.data;
  const v = visits.find((v) => v.appointmentId === rx?.appointmentId);
  if (!rx) return query.error ? <ErrorBox error={query.error} /> : <Loader />;
  return (
    <>
      <Header
        heading="Prescription"
        back="/patient/prescriptions"
        sub={v && person(v, "patient") + " · " + v.patientName}
      />
      <Contents rx={rx} />
    </>
  );
}
function Contents({ rx, edit }: { rx: Rx; edit?: (i: Item) => void }) {
  return (
    <Panel heading="Medicines" action={<Tag status={rx.status} />}>
      {rx.issuedAt && <p>Issued {calendar(rx.issuedAt)}</p>}
      {rx.items.map((i) => (
        <div className="row" key={i.id}>
          <div className="grow">
            <strong>
              {i.medicineName} · {i.dosage}
            </strong>
            <p>
              {i.frequency} · {i.duration}
            </p>
            <p>{i.instructions}</p>
          </div>
          {edit && (
            <button className="outline" onClick={() => edit(i)}>
              Edit
            </button>
          )}
        </div>
      ))}
      {rx.instructions && (
        <p className="my-3 whitespace-pre-wrap">{rx.instructions}</p>
      )}
      {rx.status === "ISSUED" && (
        <button className="outline mt-4" onClick={() => window.print()}>
          <Printer />
          Print prescription
        </button>
      )}
    </Panel>
  );
}
function Editor({ visit }: { visit: Visit }) {
  const id = visit.appointmentId,
    { notify } = useUser();
  const key = ["draft", id],
    draft = useData(key, () => api.draft(id)),
    rx = draft.data;
  const [edit, set] = useState<Item | "new" | "issue" | null>(null),
    { error, busy, run, setError } = useAction();
  const item = typeof edit === "object" ? edit : null,
    close = () => {
      set(null);
      setError("");
    };
  if (draft.isLoading) return <Loader />;
  if (draft.error) return <ErrorBox error={draft.error} />;
  if (!rx)
    return (
      <Panel heading="New prescription">
        <form
          className="stack"
          onSubmit={(e) => {
            const b = values(e);
            void run(async () => {
              cache.setQueryData(key, await api.createRx(id, b.instructions));
              notify("Draft created");
            });
          }}
        >
          <Field
            name="instructions"
            label="General instructions (optional)"
            type="area"
            maxLength={4000}
          />
          <p>
            These instructions will be fixed once you create the draft. Add
            individual medicines in the next step.
          </p>
          <ErrorBox error={error} />
          <Submit busy={busy}>Create draft</Submit>
        </form>
      </Panel>
    );
  return (
    <div className="stack">
      <Contents rx={rx} edit={rx.status === "DRAFT" ? set : undefined} />
      {rx.status === "DRAFT" && (
        <div className="actions">
          <button className="outline" onClick={() => set("new")}>
            <Plus />
            Add medicine
          </button>
          <button
            onClick={() => set("issue")}
            disabled={!rx.items.length || visit.status !== "COMPLETED"}
          >
            Issue prescription
          </button>
          {visit.status !== "COMPLETED" && (
            <p>Complete the appointment before issuing.</p>
          )}
        </div>
      )}
      {edit === "issue" ? (
        <Modal heading="Issue prescription?" close={close}>
          <p className="mb-4">
            The patient will be able to read it. Issued prescriptions cannot be
            edited.
          </p>
          <ErrorBox error={error} />
          <button
            disabled={busy}
            onClick={() =>
              void run(async () => {
                cache.setQueryData(key, await api.issue(rx.id));
                close();
                notify("Prescription issued");
              })
            }
          >
            Confirm issue
          </button>
        </Modal>
      ) : (
        edit && (
          <Modal
            heading={item ? "Edit medicine" : "Add medicine"}
            close={close}
          >
            <form
              className="stack"
              onSubmit={(e) => {
                const b = values(e);
                void run(async () => {
                  cache.setQueryData(
                    key,
                    await api.saveItem(rx.id, b, item?.id),
                  );
                  close();
                  notify("Medicine saved");
                });
              }}
            >
              <Field
                label="Medicine name"
                name="medicineName"
                initial={item?.medicineName}
                maxLength={200}
                required
              />
              <Field
                label="Dosage"
                name="dosage"
                initial={item?.dosage}
                maxLength={100}
                required
              />
              <Field
                label="Frequency"
                name="frequency"
                initial={item?.frequency}
                maxLength={100}
                required
              />
              <Field
                label="Duration"
                name="duration"
                initial={item?.duration}
                maxLength={100}
                required
              />
              <Field
                label="Instructions"
                name="instructions"
                type="area"
                initial={item?.instructions}
                maxLength={4000}
              />
              <ErrorBox error={error} />
              <Submit busy={busy}>Save medicine</Submit>
            </form>
          </Modal>
        )
      )}
    </div>
  );
}

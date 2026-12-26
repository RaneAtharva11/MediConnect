import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import {
  ArrowRight,
  BadgeCheck,
  CalendarPlus,
  ChevronLeft,
  ChevronRight,
  Search,
  Stethoscope,
  Trash2,
  Clock3,
} from "lucide-react";
import { api, useData, type Doctor, type Slot } from "./api";
import {
  Header,
  Panel,
  Empty,
  Avatar,
  Tag,
  Field,
  Submit,
  Loader,
  ErrorBox,
  Modal,
  doctorName,
  time,
  calendar,
  dateInput,
  day,
  useAction,
  useNow,
  useUser,
  values,
} from "./ui";

const zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
function DoctorCard({ d, details = false }: { d: Doctor; details?: boolean }) {
  return (
    <div className="doctorCard">
      <Avatar name={d.fullName} />
      <div className="grow">
        <h2>
          {doctorName(d.fullName)} <BadgeCheck className="verified" size={18} />
        </h2>
        <strong>
          {d.specializations.map((x) => x.name).join(" · ") || d.qualification}
        </strong>
        <p>
          {d.specializations.length ? d.qualification + " · " : ""}
          {d.experienceYears} years of experience
        </p>
        {details && d.bio && <p className="mt-3">{d.bio}</p>}
      </div>
      <div className="price">
        <strong>₹{d.consultationFee.toLocaleString("en-IN")}</strong>
        <small> per visit</small>
        {!details && (
          <Link className="btn small" to={d.id}>
            View slots <ArrowRight />
          </Link>
        )}
      </div>
    </div>
  );
}

export function Directory() {
  const [filters, set] = useState({ name: "", specialization: "", date: "" }),
    [page, go] = useState(0);
  const specialties = useData(["specialties"], api.specialties);
  const q = useData(["directory", filters, page], () =>
    api.search({ ...filters, zone, page: String(page), size: "10" }),
  );
  return (
    <>
      <Header
        heading="Find a doctor"
        sub="Search verified doctors and choose a video appointment."
      />
      <form
        className="panel filters"
        onSubmit={(e) => {
          const b = values(e);
          set({ name: b.name, specialization: b.specialization, date: b.date });
          go(0);
        }}
      >
        <label>
          Doctor name
          <span className="control">
            <Search />
            <input name="name" placeholder="Search by name" />
          </span>
        </label>
        <label>
          Specialization
          <select name="specialization">
            <option value="">All specialties</option>
            {specialties.data?.map((s) => (
              <option key={s.id}>{s.name}</option>
            ))}
          </select>
        </label>
        <Field label="Available on" name="date" type="date" min={dateInput()} />
        <Submit busy={q.isFetching}>Search</Submit>
      </form>
      <div className="between mt-7 mb-4">
        <h2>Verified doctors</h2>
        <small>{zone}</small>
      </div>
      <ErrorBox error={q.error || specialties.error} />
      {q.isLoading ? (
        <Loader />
      ) : (
        <div className="stack">
          {q.data?.map((d) => (
            <Panel key={d.id}>
              <DoctorCard d={d} />
            </Panel>
          ))}
          {!q.error && !q.data?.length && (
            <Panel>
              <Empty icon={Stethoscope}>
                No matching doctors. Try a different name, date or specialty.
              </Empty>
            </Panel>
          )}
        </div>
      )}
      {(page > 0 || q.data?.length === 10) && (
        <div className="pager">
          <button
            className="quiet"
            disabled={!page}
            onClick={() => go(page - 1)}
          >
            Previous
          </button>
          Page {page + 1}
          <button
            className="quiet"
            disabled={q.data?.length !== 10}
            onClick={() => go(page + 1)}
          >
            Next
          </button>
        </div>
      )}
    </>
  );
}

export function Booking() {
  const id = useParams().id!,
    navigate = useNavigate(),
    { notify } = useUser();
  const doctor = useData(["doctor", id], () => api.doctor(id));
  const slots = useData(["open", id], () => api.bookable(id), true, 30000);
  const now = useNow(),
    [selected, select] = useState(""),
    [date, choose] = useState("");
  const future = slots.data?.filter((s) => Date.parse(s.startAt) > now) || [];
  const days = [...new Set(future.map((s) => day(s.startAt)))],
    current = days.includes(date) ? date : days[0];
  const options = future.filter((s) => day(s.startAt) === current),
    slot = options.find((s) => s.id === selected);
  const { run, error, busy } = useAction();
  return (
    <>
      <Header heading="Book appointment" back="/patient/doctors" />
      <ErrorBox error={doctor.error || slots.error} />
      {doctor.data && (
        <Panel>
          <DoctorCard d={doctor.data} details />
        </Panel>
      )}
      <div className="columns mt-5">
        <Panel heading="Choose a time">
          <p>Times shown in {zone}</p>
          {slots.isLoading ? (
            <Loader />
          ) : !days.length ? (
            <Empty>No appointments available yet.</Empty>
          ) : (
            <>
              <div className="days">
                {days.map((d) => (
                  <button
                    className={current === d ? "" : "outline"}
                    key={d}
                    onClick={() => {
                      choose(d);
                      select("");
                    }}
                  >
                    {calendar(d + "T12:00")
                      .split(" ")
                      .slice(0, 3)
                      .join(" ")}
                  </button>
                ))}
              </div>
              <div className="wrap">
                {options.map((s) => (
                  <button
                    key={s.id}
                    className={"small " + (selected === s.id ? "" : "outline")}
                    onClick={() => select(s.id)}
                  >
                    {time(s.startAt)} – {time(s.endAt)}
                  </button>
                ))}
              </div>
            </>
          )}
        </Panel>
        <Panel heading="Appointment details">
          <form
            className="stack"
            onSubmit={(e) => {
              const b = values(e);
              if (slot)
                void run(async () => {
                  try {
                    const r = await api.book(slot.id, b.reason);
                    notify("Appointment confirmed");
                    navigate("/patient/appointments/" + r.appointmentId);
                  } catch (err) {
                    void slots.refetch();
                    throw err;
                  }
                });
            }}
          >
            {slot ? (
              <div className="notice">
                {calendar(slot.startAt)} · {time(slot.startAt)} –{" "}
                {time(slot.endAt)}
              </div>
            ) : (
              <p>Select an available time to continue.</p>
            )}
            <Field
              type="area"
              name="reason"
              label="Reason for your visit"
              placeholder="What would you like to discuss?"
              required
            />
            <ErrorBox error={error} />
            <button disabled={!slot || busy}>
              Confirm booking <ArrowRight />
            </button>
          </form>
        </Panel>
      </div>
    </>
  );
}

function CalendarGrid({
  date,
  select,
  slots,
}: {
  date: string;
  select: (v: string) => void;
  slots: Slot[];
}) {
  const d = new Date(date + "T12:00"),
    y = d.getFullYear(),
    month = d.getMonth(),
    offset = new Date(y, month, 1).getDay();
  function move(n: number) {
    select(dateInput(new Date(y, month + n, 1)));
  }
  return (
    <>
      <div className="between">
        <button
          className="quiet square"
          aria-label="Previous month"
          onClick={() => move(-1)}
        >
          <ChevronLeft />
        </button>
        <h2>{d.toLocaleString("en-IN", { month: "long", year: "numeric" })}</h2>
        <button
          className="quiet square"
          aria-label="Next month"
          onClick={() => move(1)}
        >
          <ChevronRight />
        </button>
      </div>
      <div className="calendar">
        {"Su Mo Tu We Th Fr Sa".split(" ").map((s) => (
          <small key={s}>{s}</small>
        ))}
        {Array.from({ length: offset }, (_, i) => (
          <span key={"gap" + i} />
        ))}
        {Array.from({ length: new Date(y, month + 1, 0).getDate() }, (_, i) => {
          const iso = dateInput(new Date(y, month, i + 1));
          return (
            <button
              key={iso}
              aria-label={iso}
              className={
                iso === date ? "" : iso === dateInput() ? "soft" : "quiet"
              }
              onClick={() => select(iso)}
            >
              {i + 1}
              {slots.some((s) => day(s.startAt) === iso) && <i />}
            </button>
          );
        })}
      </div>
    </>
  );
}

export function Availability() {
  const [date, select] = useState(dateInput()),
    [adding, show] = useState(false),
    now = useNow();
  const q = useData(["slots"], api.slots, true, 30000);
  const { run, busy, error, setError } = useAction(),
    { notify } = useUser();
  const list = q.data?.filter((s) => day(s.startAt) === date) ?? [];
  return (
    <>
      <Header
        heading="Availability"
        sub={"Manage your calendar in " + zone + "."}
      >
        <button
          onClick={() => {
            setError("");
            show(true);
          }}
        >
          <CalendarPlus /> Add slot
        </button>
      </Header>
      <div className="columns">
        <Panel>
          <CalendarGrid date={date} select={select} slots={q.data || []} />
        </Panel>
        <Panel
          heading={calendar(date + "T12:00")}
          action={
            <button className="link" onClick={() => select(dateInput())}>
              Today
            </button>
          }
        >
          <ErrorBox error={q.error || (!adding && error)} />
          {q.isLoading ? (
            <Loader />
          ) : !list.length ? (
            <Empty icon={Clock3}>No slots on this date</Empty>
          ) : (
            list.map((s) => (
              <div className="row" key={s.id}>
                <div className="grow">
                  <strong>
                    {time(s.startAt)} – {time(s.endAt)}
                  </strong>
                  <div>
                    <Tag status={s.status} />
                  </div>
                </div>
                {Date.parse(s.startAt) > now && s.status !== "BOOKED" && (
                  <>
                    <button
                      className="outline small"
                      disabled={busy}
                      onClick={() =>
                        run(() => api.block(s.id, s.status === "AVAILABLE"))
                      }
                    >
                      {s.status === "AVAILABLE" ? "Block" : "Unblock"}
                    </button>
                    <button
                      className="square quiet danger"
                      aria-label="Delete slot"
                      disabled={busy}
                      onClick={() => {
                        if (confirm("Remove this unused slot?"))
                          void run(() => api.removeSlot(s.id));
                      }}
                    >
                      <Trash2 />
                    </button>
                  </>
                )}
              </div>
            ))
          )}
        </Panel>
      </div>
      {adding && (
        <Modal heading="Add availability" close={() => show(false)}>
          <form
            className="stack"
            onSubmit={(e) => {
              const b = values(e);
              void run(async () => {
                const a = new Date(b.date + "T" + b.start),
                  z = new Date(b.date + "T" + b.end);
                if (a.getTime() <= Date.now() || z <= a)
                  throw new Error(
                    "Choose a future start time and a later end time.",
                  );
                await api.createSlot(a.toISOString(), z.toISOString());
                select(b.date);
                show(false);
                notify("Slot added");
              });
            }}
          >
            <Field
              type="date"
              name="date"
              label="Date"
              required
              min={dateInput()}
              initial={date < dateInput() ? dateInput() : date}
            />
            <div className="fields">
              <Field type="time" name="start" label="Start time" required />
              <Field type="time" name="end" label="End time" required />
            </div>
            <p>All times in {zone}. Adjacent slots are allowed.</p>
            <ErrorBox error={error} />
            <Submit busy={busy}>Save slot</Submit>
          </form>
        </Modal>
      )}
    </>
  );
}

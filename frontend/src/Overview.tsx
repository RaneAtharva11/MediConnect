import { Link } from "react-router-dom";
import { useState } from "react";
import {
  CalendarDays,
  CalendarPlus,
  Clock3,
  Users,
  Bell,
  FileText,
  CalendarClock,
  FolderHeart,
  Stethoscope,
  ArrowRight,
  ArrowUpRight,
  Video,
  Upload,
  ChevronRight,
  CheckCheck,
  Pill,
  CalendarCheck2,
  CalendarX2,
  ChevronLeft,
} from "lucide-react";
import { api, useData, type Visit } from "./api";
import {
  useUser,
  useVisits,
  useNow,
  calendar,
  time,
  person,
  active,
  day,
  dateInput,
  doctorName,
  Header,
  Empty,
  Panel,
  Loader,
  ErrorBox,
  useAction,
} from "./ui";
import { VisitRow } from "./Visits";

export function Dashboard() {
  const { role, me } = useUser(),
    patient = role === "patient",
    base = "/" + role + "/";
  const visits = useVisits(),
    now = useNow(),
    data = visits.data || [];
  const count = useData(["count"], api.unread);
  const files = useData(
    ["files", undefined],
    () => api.files(),
    patient,
    30000,
  );
  const rx = useData(["prescriptions"], api.prescriptions, patient, 30000);
  const slots = useData(["slots"], api.slots, !patient);
  const profile = useData(["profile"], api.profile, !patient);
  const upcoming = data
    .filter((v) => v.status === "CONFIRMED" && Date.parse(v.endAt) > now)
    .reverse();
  const next = upcoming[0],
    today = upcoming.filter((v) => day(v.startAt) === dateInput());
  const stats = patient
    ? [
        {
          icon: CalendarDays,
          label: "Upcoming visits",
          value: visits.data && upcoming.length,
          to: "appointments",
        },
        {
          icon: FolderHeart,
          label: "Medical records",
          value: files.data?.length,
          to: "medical-records",
        },
        {
          icon: Bell,
          label: "Unread alerts",
          value: count.data?.unreadCount,
          to: "notifications",
        },
      ]
    : [
        {
          icon: CalendarDays,
          label: "Today’s visits",
          value: visits.data && today.length,
          to: "appointments",
        },
        {
          icon: Users,
          label: "My patients",
          value: visits.data && new Set(data.map((v) => v.patientId)).size,
          to: "patients",
        },
        {
          icon: Clock3,
          label: "Open slots",
          value: slots.data?.filter(
            (s) => s.status === "AVAILABLE" && Date.parse(s.startAt) > now,
          ).length,
          to: "availability",
        },
      ];
  const h = new Date().getHours();
  const first = me.fullName.replace(/^dr\.? /i, "").split(" ")[0];
  const pending =
    profile.data && profile.data.verificationStatus !== "VERIFIED";
  const url = next
    ? base + "appointments/" + next.appointmentId
    : base + (patient ? "doctors" : "availability");
  const actions = patient
    ? [
        { icon: Stethoscope, title: "Find a doctor", to: "doctors" },
        {
          icon: Upload,
          title: "Upload a record",
          to: "medical-records?upload=1",
        },
        { icon: Pill, title: "View prescriptions", to: "prescriptions" },
      ]
    : [
        {
          icon: CalendarPlus,
          title: "Manage availability",
          to: "availability",
        },
        { icon: Users, title: "My patients", to: "patients" },
        { icon: FileText, title: "Write a prescription", to: "prescriptions" },
      ];
  return (
    <>
      <Header
        heading={
          "Good " +
          (h < 12 ? "morning" : h < 17 ? "afternoon" : "evening") +
          ", " +
          (patient ? first : doctorName(first)) +
          "!"
        }
        sub={
          patient
            ? "Here’s your health overview."
            : "Here’s your practice overview."
        }
      >
        <span className="dateLabel">
          <CalendarDays size={17} />
          {calendar(new Date().toISOString())}
        </span>
      </Header>
      <ErrorBox
        error={
          visits.error ||
          files.error ||
          slots.error ||
          rx.error ||
          profile.error ||
          count.error
        }
      />
      {pending && (
        <div className="notice mb-5">
          Verification is {profile.data?.verificationStatus.toLowerCase()}. Only
          verified doctors appear in search.{" "}
          <Link to="/doctor/profile">Review your profile</Link>
        </div>
      )}
      <div className="stats">
        {stats.map(({ icon: Icon, label, value, to }) => (
          <Link to={base + to} key={label}>
            <span className="icon">
              <Icon />
            </span>
            <div>
              <p>{label}</p>
              <strong>{value ?? "—"}</strong>
            </div>
            <ArrowUpRight className="corner" size={18} />
          </Link>
        ))}
      </div>
      <div className="overview">
        <div className="banner">
          <div>
            <span className="eyebrow">
              <Video size={16} />
              {next
                ? "Next appointment"
                : patient
                  ? "Video visits"
                  : "Your schedule"}
            </span>
            <h2>
              {next
                ? person(next, role)
                : patient
                  ? "Meet a doctor online"
                  : "Plan your availability"}
            </h2>
            <p>
              {next
                ? calendar(next.startAt) +
                  " · " +
                  time(next.startAt) +
                  " – " +
                  time(next.endAt)
                : patient
                  ? "Choose a verified doctor and a time that works for you."
                  : "Set your hours so patients can book video visits with you."}
            </p>
            <Link
              className="btn"
              to={
                next && active(next, now)
                  ? base + "consultation/" + next.appointmentId
                  : url
              }
            >
              {next
                ? active(next, now)
                  ? "Join consultation"
                  : "View appointment"
                : patient
                  ? "Book appointment"
                  : "Manage availability"}
              <ArrowRight size={17} />
            </Link>
          </div>
          <img src="/doctor.png" alt="" />
        </div>
        <Panel heading="Quick actions">
          {actions.map(({ icon: Icon, title, to }) => (
            <Link className="quick" key={to} to={base + to}>
              <span className="icon">
                <Icon />
              </span>
              {title}
              <ChevronRight size={17} />
            </Link>
          ))}
        </Panel>
      </div>
      <div className="overview">
        <Panel
          heading={patient ? "Upcoming appointments" : "Today’s schedule"}
          action={<Link to={base + "appointments"}>View all</Link>}
        >
          {visits.isLoading ? (
            <Loader />
          ) : (patient ? upcoming : today).length ? (
            (patient ? upcoming : today)
              .slice(0, 4)
              .map((v: Visit) => <VisitRow key={v.appointmentId} v={v} />)
          ) : (
            <Empty icon={CalendarClock}>
              {patient
                ? "No upcoming appointments"
                : "No more appointments today"}
            </Empty>
          )}
        </Panel>
        {patient ? (
          <Panel
            heading="Recent records"
            action={<Link to={base + "medical-records"}>View all</Link>}
          >
            {files.data?.slice(0, 2).map((f) => (
              <Link
                className="quick"
                key={f.id}
                to={base + "medical-records?file=" + f.id}
              >
                <FileText />
                {f.documentName}
              </Link>
            ))}
            {rx.data?.slice(0, 2).map((r) => (
              <Link
                className="quick"
                key={r.id}
                to={base + "prescriptions?rx=" + r.id}
              >
                <Pill />
                Prescription · {calendar(r.issuedAt!)}
              </Link>
            ))}
            {!files.data?.length && !rx.data?.length && (
              <Empty icon={FolderHeart}>No records or prescriptions yet</Empty>
            )}
          </Panel>
        ) : (
          <Panel heading="Needs attention">
            <Link className="quick" to={base + "appointments"}>
              <CalendarCheck2 />
              {
                data.filter(
                  (v) => v.status === "CONFIRMED" && Date.parse(v.endAt) <= now,
                ).length
              }{" "}
              past visits to review
            </Link>
            <Link className="quick" to={base + "notifications"}>
              <Bell />
              {count.data?.unreadCount || 0} unread notifications
            </Link>
          </Panel>
        )}
      </div>
    </>
  );
}

export function Notifications() {
  const [page, setPage] = useState(0);
  const { role } = useUser();
  const q = useData(["alerts", page], () => api.alerts(page), true, 30000);
  const { run, error, busy } = useAction();
  return (
    <>
      <Header
        heading="Notifications"
        sub="Updates about your appointments and prescriptions."
      />
      <Panel>
        <ErrorBox error={q.error || error} />
        {q.isLoading ? (
          <Loader />
        ) : !q.data?.length ? (
          <Empty icon={Bell}>No notifications here</Empty>
        ) : (
          q.data.map((n) => {
            const rx = n.notificationType === "PRESCRIPTION_ISSUED",
              Icon = rx
                ? Pill
                : n.notificationType === "APPOINTMENT_CANCELLED"
                  ? CalendarX2
                  : CalendarCheck2;
            return (
              <div
                className={"row alertRow " + (!n.isRead ? "unread" : "")}
                key={n.id}
              >
                <span className="icon">
                  <Icon />
                </span>
                <div className="grow">
                  <Link
                    to={"/" + role + (rx ? "/prescriptions" : "/appointments")}
                    onClick={() => {
                      if (!n.isRead) void run(() => api.read(n.id));
                    }}
                  >
                    {n.title}
                  </Link>
                  <p>{n.message}</p>
                  <small>
                    {calendar(n.createdAt)} · {time(n.createdAt)}
                  </small>
                </div>
                {n.isRead ? (
                  <CheckCheck size={18} />
                ) : (
                  <button
                    className="outline small"
                    disabled={busy}
                    onClick={() => run(() => api.read(n.id))}
                  >
                    Mark as read
                  </button>
                )}
              </div>
            );
          })
        )}
        <div className="pager">
          <button
            className="quiet"
            disabled={!page}
            onClick={() => setPage(page - 1)}
          >
            <ChevronLeft /> Previous
          </button>
          Page {page + 1}
          <button
            className="quiet"
            disabled={q.data?.length !== 10}
            onClick={() => setPage(page + 1)}
          >
            Next <ChevronRight />
          </button>
        </div>
      </Panel>
    </>
  );
}

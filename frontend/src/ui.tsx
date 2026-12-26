import {
  createContext,
  useContext,
  useEffect,
  useRef,
  useState,
  type ReactNode,
  type FormEvent,
} from "react";
import { Link } from "react-router-dom";
import {
  ArrowLeft,
  LoaderCircle,
  X,
  CalendarDays,
  AlertCircle,
  type LucideIcon,
} from "lucide-react";
import {
  api,
  cache,
  useData,
  type Account,
  type Role,
  type Visit,
} from "./api";

export const UserContext = createContext<{
  me: Account;
  role: Role;
  notify: (s: string) => void;
}>(null!);
export const useUser = () => useContext(UserContext);
export function useVisits() {
  const { role } = useUser();
  return useData(["visits"], () => api.visits(role), true, 30000);
}
export const calendar = (s: string) =>
  new Date(s).toLocaleDateString("en-IN", {
    weekday: "short",
    day: "numeric",
    month: "short",
    year: "numeric",
  });
export const time = (s: string) =>
  new Date(s).toLocaleTimeString("en-IN", {
    hour: "numeric",
    minute: "2-digit",
    hour12: true,
  });
export const dateInput = (d = new Date()) =>
  [
    d.getFullYear(),
    String(d.getMonth() + 1).padStart(2, "0"),
    String(d.getDate()).padStart(2, "0"),
  ].join("-");
export const day = (s: string) => dateInput(new Date(s));
export const title = (s: string) =>
  s
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/\b[a-z]/g, (c) => c.toUpperCase());
export const doctorName = (s: string) => (/^dr[. ]/i.test(s) ? s : "Dr. " + s);
export const person = (v: Visit, role: Role) =>
  role === "patient" ? doctorName(v.doctorName) : v.patientName;
export const active = (v: Visit, now = Date.now()) =>
  v.status === "CONFIRMED" &&
  Date.parse(v.startAt) <= now &&
  now < Date.parse(v.endAt);
export function useNow(ms = 15000) {
  const [now, set] = useState(Date.now);
  useEffect(() => {
    const t = setInterval(() => set(Date.now()), ms);
    return () => clearInterval(t);
  }, [ms]);
  return now;
}
export const values = (e: FormEvent<HTMLFormElement>) => {
  e.preventDefault();
  return Object.fromEntries(new FormData(e.currentTarget)) as Record<
    string,
    string
  >;
};
export function useAction() {
  const [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const lock = useRef(false);
  async function run(task: () => Promise<unknown>, refresh = true) {
    if (lock.current) return;
    lock.current = true;
    setBusy(true);
    setError("");
    try {
      await task();
      if (refresh) void cache.invalidateQueries();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Please try again.");
    } finally {
      lock.current = false;
      setBusy(false);
    }
  }
  return { busy, error, run, setError };
}
export function Brand() {
  return (
    <span className="brand">
      <img src="/mark.svg" alt="" />
      Medi<span>Connect</span>
    </span>
  );
}
export function Loader() {
  return (
    <div className="center muted" role="status">
      <LoaderCircle className="animate-spin" /> Loading…
    </div>
  );
}
export function ErrorBox({ error }: { error: unknown }) {
  return error ? (
    <div className="error" role="alert">
      <AlertCircle size={18} />
      {error instanceof Error ? error.message : String(error)}
    </div>
  ) : null;
}
export function Empty({
  children,
  icon: Icon = CalendarDays,
}: {
  children: ReactNode;
  icon?: LucideIcon;
}) {
  return (
    <div className="empty">
      <span className="icon">
        <Icon />
      </span>
      <div>{children}</div>
    </div>
  );
}
export function Avatar({ name }: { name: string }) {
  return (
    <span className="avatar">
      {name
        .replace(/^dr\.? /i, "")
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map((x) => x[0])
        .join("")
        .toUpperCase()}
    </span>
  );
}
export function Tag({ status }: { status: string }) {
  return <span className={"tag " + status}>{title(status)}</span>;
}
export function Header({
  heading,
  sub,
  children,
  back,
}: {
  heading: string;
  sub?: string;
  children?: ReactNode;
  back?: string;
}) {
  return (
    <>
      <div className="pageHead">
        <div>
          {back && (
            <Link className="back" to={back}>
              <ArrowLeft size={16} /> Back
            </Link>
          )}
          <h1>{heading}</h1>
          {sub && <p>{sub}</p>}
        </div>
        {children}
      </div>
    </>
  );
}
export function Panel({
  heading,
  action,
  children,
}: {
  heading?: string;
  action?: ReactNode;
  children: ReactNode;
}) {
  return (
    <section className="panel">
      {heading && (
        <div className="between mb-4">
          <h2>{heading}</h2>
          {action}
        </div>
      )}
      {children}
    </section>
  );
}
export function Modal({
  heading,
  close,
  children,
}: {
  heading: string;
  close: () => void;
  children: ReactNode;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const el = ref.current!;
    el.showModal();
    return () => el.close();
  }, []);
  return (
    <dialog
      ref={ref}
      onCancel={(e) => {
        e.preventDefault();
        close();
      }}
    >
      <div className="between mb-5">
        <h2>{heading}</h2>
        <button
          type="button"
          className="quiet square"
          aria-label="Close"
          onClick={close}
        >
          <X />
        </button>
      </div>
      {children}
    </dialog>
  );
}
export function Field({
  label,
  name,
  type = "text",
  initial,
  required,
  maxLength,
  ...props
}: {
  label: string;
  name: string;
  type?: string;
  initial?: string | number | null;
  required?: boolean;
  maxLength?: number;
  min?: string | number;
  max?: string | number;
  step?: string;
  placeholder?: string;
  autoComplete?: string;
  minLength?: number;
}) {
  return (
    <label>
      {label}
      {type === "area" ? (
        <textarea
          name={name}
          defaultValue={initial ?? ""}
          required={required}
          maxLength={maxLength ?? 2000}
          {...props}
        />
      ) : (
        <input
          type={type}
          name={name}
          defaultValue={initial ?? ""}
          required={required}
          maxLength={maxLength}
          {...props}
        />
      )}
    </label>
  );
}
export function Submit({
  busy,
  children,
}: {
  busy: boolean;
  children: ReactNode;
}) {
  return (
    <button type="submit" disabled={busy}>
      {busy && <LoaderCircle className="animate-spin" size={18} />}
      {children}
    </button>
  );
}

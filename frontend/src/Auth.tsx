import { useState, type FormEvent } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import {
  ArrowRight,
  ArrowLeft,
  Eye,
  EyeOff,
  LockKeyhole,
  Mail,
  ShieldCheck,
  Stethoscope,
  UserRound,
  CheckCircle2,
} from "lucide-react";
import { api, identity, type Role } from "./api";
import { Brand, ErrorBox, Field, Modal, Submit, useAction, values } from "./ui";

function Secret({
  name,
  label,
  login = false,
}: {
  name: string;
  label: string;
  login?: boolean;
}) {
  const [show, set] = useState(false);
  return (
    <label>
      {label}
      <span className="control">
        <LockKeyhole />
        <input
          type={show ? "text" : "password"}
          required
          name={name}
          minLength={login ? 1 : 12}
          maxLength={72}
          autoComplete={login ? "current-password" : "new-password"}
          placeholder={
            login
              ? "Enter your password"
              : name === "confirm"
                ? "Repeat your password"
                : "At least 12 characters"
          }
        />
        <button
          type="button"
          className="quiet square"
          aria-label={show ? "Hide password" : "Show password"}
          onClick={() => set(!show)}
        >
          {show ? <EyeOff /> : <Eye />}
        </button>
      </span>
    </label>
  );
}

export function Auth({
  onLogin,
  expired,
}: {
  onLogin: (s: string) => void;
  expired: boolean;
}) {
  const { pathname, hash } = useLocation(),
    navigate = useNavigate();
  const register = pathname === "/register",
    forgot = pathname === "/forgot-password",
    reset = pathname === "/reset-password",
    login = !register && !forgot && !reset;
  const [role, setRole] = useState<Role>("patient"),
    [done, setDone] = useState(false),
    [terms, showTerms] = useState(false);
  const { run, busy, error } = useAction();
  const email = localStorage.getItem("mc.email") || "";
  function submit(e: FormEvent<HTMLFormElement>) {
    const { password, confirm, email, remember, ...fields } = values(e);
    void run(async () => {
      if (!login && !forgot && password !== confirm)
        throw new Error("The passwords do not match.");
      if (forgot) {
        await api.forgot(email);
        setDone(true);
        return;
      }
      if (reset) {
        const key = new URLSearchParams(hash.slice(1)).get("token");
        if (!key) throw new Error("Open the reset link in your email.");
        await api.reset(key, password);
        setDone(true);
        return;
      }
      if (register) {
        const data =
          role === "doctor"
            ? {
                ...fields,
                experienceYears: Number(fields.experienceYears),
                consultationFee: Number(fields.consultationFee),
              }
            : fields;
        await api.register(role, { ...data, email, password });
      }
      const { accessToken } = await api.login(email, password);
      const user = identity(accessToken);
      if (!user)
        throw new Error("Restart the updated backend and sign in again.");
      if (login) {
        if (remember) localStorage.setItem("mc.email", email);
        else localStorage.removeItem("mc.email");
      }
      onLogin(accessToken);
      navigate("/" + user.role + (register ? "/profile" : "/dashboard"), {
        replace: true,
      });
    }, false);
  }
  return (
    <main className="auth">
      <section className="intro">
        <Brand />
        <div className="introContent">
          <img
            className="heroArt"
            src="/doctor.png"
            alt="Doctor reviewing a tablet"
          />
          <h2>
            Your health, <span>connected.</span>
          </h2>
          <p>
            Book appointments, meet your doctor online and keep your health
            records in one place.
          </p>
        </div>
        <div className="waves" />
      </section>
      <section className="authRight">
        <div className={"authBox " + (register ? "register" : "")}>
          {!login && (
            <Link className="back" to="/login">
              <ArrowLeft size={16} /> Back to sign in
            </Link>
          )}
          {done ? (
            <>
              <CheckCircle2 className="text-teal-600 mb-4" size={42} />
              <h1>{forgot ? "Check your inbox" : "Password updated"}</h1>
              <p>
                {forgot
                  ? "If the email matches an active account, a reset link will arrive shortly. It expires after 15 minutes."
                  : "You can now sign in with your new password."}
              </p>
              <Link to="/login" className="btn mt-7">
                Return to sign in
              </Link>
            </>
          ) : (
            <>
              <h1>
                {login
                  ? "Welcome back"
                  : register
                    ? "Create your account"
                    : forgot
                      ? "Forgot password?"
                      : "Reset password"}
              </h1>
              <p>
                {login
                  ? "Sign in to your MediConnect account."
                  : register
                    ? "Choose how you’ll use MediConnect."
                    : forgot
                      ? "Enter your email to request a password reset link."
                      : "Choose a new password for your account."}
              </p>
              {login && expired && (
                <p className="notice">
                  Your session expired. Please sign in again.
                </p>
              )}
              <form onSubmit={submit} className="stack">
                {register && (
                  <>
                    <div className="roles">
                      {(["patient", "doctor"] as const).map((r) => (
                        <button
                          type="button"
                          key={r}
                          aria-pressed={role === r}
                          onClick={() => setRole(r)}
                        >
                          {r === "patient" ? <UserRound /> : <Stethoscope />}
                          {r === "patient" ? "Patient" : "Doctor"}
                        </button>
                      ))}
                    </div>
                    <div className="fields">
                      <Field
                        name="fullName"
                        label="Full name"
                        maxLength={120}
                        required
                        autoComplete="name"
                      />
                      <Field
                        label="Phone number"
                        name="phone"
                        type="tel"
                        autoComplete="tel"
                        maxLength={20}
                      />
                    </div>
                  </>
                )}
                {!reset && (
                  <label>
                    Email address
                    <span className="control">
                      <Mail />
                      <input
                        type="email"
                        name="email"
                        defaultValue={register ? "" : email}
                        required
                        placeholder="you@example.com"
                        autoComplete="email"
                        maxLength={254}
                      />
                    </span>
                  </label>
                )}
                {!forgot && (
                  <div className={register ? "fields" : "stack"}>
                    <Secret
                      label={reset ? "New password" : "Password"}
                      name="password"
                      login={login}
                    />
                    {!login && (
                      <Secret label="Confirm password" name="confirm" />
                    )}
                  </div>
                )}
                {register && role === "doctor" && (
                  <div className="fields">
                    <Field
                      label="Licence number"
                      name="licenseNumber"
                      maxLength={100}
                      required
                    />
                    <Field
                      label="Qualification"
                      name="qualification"
                      maxLength={150}
                      required
                    />
                    <Field
                      label="Years of experience"
                      type="number"
                      min={0}
                      name="experienceYears"
                      required
                    />
                    <Field
                      label="Consultation fee (₹)"
                      type="number"
                      min={0}
                      step="0.01"
                      name="consultationFee"
                      required
                    />
                  </div>
                )}
                {register && (
                  <div className="inline text-sm">
                    <label className="check">
                      <input type="checkbox" required />I agree to the
                    </label>
                    <button
                      className="link"
                      type="button"
                      onClick={() => showTerms(true)}
                    >
                      terms & privacy notice
                    </button>
                  </div>
                )}
                {login && (
                  <div className="between formOptions">
                    <label className="check">
                      <input
                        type="checkbox"
                        name="remember"
                        defaultChecked={!!email}
                      />
                      Remember email
                    </label>
                    <Link to="/forgot-password">Forgot password?</Link>
                  </div>
                )}
                <ErrorBox error={error} />
                <Submit busy={busy}>
                  {login
                    ? "Sign in"
                    : register
                      ? "Create account"
                      : forgot
                        ? "Send reset link"
                        : "Update password"}
                  <ArrowRight size={19} />
                </Submit>
              </form>
              {login && (
                <div className="authFoot">
                  Don’t have an account?{" "}
                  <Link to="/register">Create account</Link>
                </div>
              )}
            </>
          )}
        </div>
        <small className="secure">
          <ShieldCheck size={17} /> Private and secure access
        </small>
      </section>
      {terms && (
        <Modal heading="Terms & privacy notice" close={() => showTerms(false)}>
          <p>
            This development service is for testing with fictional records.
            Never use it for emergency care. Your account and test records are
            stored on the MediConnect server. Linked files are shared with your
            assigned doctor. Camera and microphone access is requested when you
            open a consultation. Calls are not recorded by MediConnect.
          </p>
        </Modal>
      )}
    </main>
  );
}

import { createRoot } from "react-dom/client";
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
  NavLink,
  Link,
  useLocation,
  useNavigate,
} from "react-router-dom";
import { QueryClientProvider } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import {
  LayoutDashboard,
  CalendarDays,
  FolderHeart,
  ClipboardList,
  Users,
  CalendarClock,
  Bell,
  UserRound,
  LogOut,
  Stethoscope,
  Menu,
  X,
  CheckCircle2,
  ChevronDown,
} from "lucide-react";
import "@fontsource-variable/dm-sans";
import "./style.css";
import { api, cache, token, identity, useData, type Role } from "./api";
import { Avatar, Brand, ErrorBox, Loader, UserContext, doctorName } from "./ui";
import { Auth } from "./Auth";
import { Dashboard, Notifications } from "./Overview";
import { Directory, Booking, Availability } from "./Schedule";
import { Profile } from "./Profile";
import { Appointments, VisitDetails, Patients, PatientDetails } from "./Visits";
import { Documents } from "./Documents";
import { Prescriptions } from "./Prescriptions";
import { Room } from "./Room";

function Workspace({ role, logout }: { role: Role; logout: () => void }) {
  const [menu, setMenu] = useState(false),
    [toast, notify] = useState("");
  const { pathname } = useLocation(),
    navigate = useNavigate();
  const user = useData(["me"], () => api.me(role));
  const unread = useData(["count"], api.unread, true, 30000);
  const patient = role === "patient",
    base = "/" + role + "/",
    call = pathname.startsWith(base + "consultation/");
  const links = [
    { page: "dashboard", label: "Dashboard", icon: LayoutDashboard },
    ...(patient
      ? [{ page: "doctors", label: "Find a doctor", icon: Stethoscope }]
      : [{ page: "patients", label: "My patients", icon: Users }]),
    { page: "appointments", label: "Appointments", icon: CalendarDays },
    patient
      ? { page: "medical-records", label: "Medical records", icon: FolderHeart }
      : { page: "availability", label: "Availability", icon: CalendarClock },
    { page: "prescriptions", label: "Prescriptions", icon: ClipboardList },
    { page: "notifications", label: "Notifications", icon: Bell },
    { page: "profile", label: "My profile", icon: UserRound },
  ];
  const section =
    links.find((l) => pathname.split("/")[2] === l.page)?.label ||
    "Consultation";
  useEffect(() => {
    setMenu(false);
    window.scrollTo(0, 0);
    document.title = section + " · MediConnect";
  }, [pathname, section]);
  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => notify(""), 3400);
    return () => clearTimeout(t);
  }, [toast]);
  if (!user.data)
    return (
      <div className="screen">
        {user.error ? (
          <>
            <ErrorBox error={user.error} />
            <button onClick={() => user.refetch()}>Retry</button>
            <button className="outline" onClick={logout}>
              Sign out
            </button>
          </>
        ) : (
          <Loader />
        )}
      </div>
    );
  const me = user.data,
    name = patient ? me.fullName : doctorName(me.fullName);
  const count = unread.data?.unreadCount || 0;
  return (
    <UserContext.Provider value={{ role, me, notify }}>
      {!call && (
        <>
          {menu && (
            <button
              aria-label="Close sidebar"
              className="veil"
              onClick={() => setMenu(false)}
            />
          )}
          <aside className={menu ? "open" : ""}>
            <div className="between">
              <Link to={base + "dashboard"}>
                <Brand />
              </Link>
              <button
                className="quiet square mobile"
                aria-label="Close menu"
                onClick={() => setMenu(false)}
              >
                <X />
              </button>
            </div>
            <small className="navTitle">{role} portal</small>
            <nav>
              {links.map(({ page, label, icon: Icon }) => (
                <NavLink
                  to={base + page}
                  key={page}
                  onClick={() => setMenu(false)}
                >
                  <Icon />
                  {label}
                  {page === "notifications" && count > 0 && (
                    <span className="bubble">{count}</span>
                  )}
                </NavLink>
              ))}
            </nav>
            <button className="signout quiet" onClick={logout}>
              <LogOut /> Sign out
            </button>
          </aside>
          <header className="top">
            <div className="inline">
              <button
                className="quiet square mobile"
                aria-label="Open menu"
                onClick={() => setMenu(true)}
              >
                <Menu />
              </button>
              <strong className="sectionName">{section}</strong>
            </div>
            <div className="inline">
              <Link
                aria-label="Open notifications"
                className="bell"
                to={base + "notifications"}
              >
                <Bell />
                {count > 0 && <i />}
              </Link>
              <button
                className="quiet user"
                onClick={() => navigate(base + "profile")}
              >
                <Avatar name={name} />
                <span>{name}</span>
                <ChevronDown size={16} />
              </button>
            </div>
          </header>
        </>
      )}
      <main className={call ? "callPage" : "workspace"}>
        <div className={call ? "" : "content"}>
          <Routes>
            <Route path={base + "dashboard"} element={<Dashboard />} />
            <Route path={base + "profile"} element={<Profile />} />
            <Route path={base + "appointments"} element={<Appointments />} />
            <Route
              path={base + "appointments/:id"}
              element={<VisitDetails />}
            />
            <Route path={base + "consultation/:id"} element={<Room />} />
            <Route path={base + "prescriptions"} element={<Prescriptions />} />
            <Route path={base + "notifications"} element={<Notifications />} />
            {patient ? (
              <>
                <Route path="/patient/doctors" element={<Directory />} />
                <Route path="/patient/doctors/:id" element={<Booking />} />
                <Route
                  path="/patient/medical-records"
                  element={<Documents />}
                />
              </>
            ) : (
              <>
                <Route path="/doctor/availability" element={<Availability />} />
                <Route path="/doctor/patients" element={<Patients />} />
                <Route
                  path="/doctor/patients/:id"
                  element={<PatientDetails />}
                />
              </>
            )}
            <Route
              path="*"
              element={<Navigate replace to={base + "dashboard"} />}
            />
          </Routes>
        </div>
      </main>
      {toast && (
        <div className="toast" role="status">
          <CheckCircle2 />
          {toast}
        </div>
      )}
    </UserContext.Provider>
  );
}

function App() {
  const [user, set] = useState(() => identity()),
    [expired, setExpired] = useState(false);
  const { pathname } = useLocation();
  function clear(timeout = false) {
    sessionStorage.removeItem("mc.access");
    cache.clear();
    set(null);
    setExpired(timeout);
  }
  useEffect(() => {
    function expire() {
      clear(true);
    }
    window.addEventListener("sessionexpired", expire);
    const timer = setInterval(() => {
      if (token() && !identity()) expire();
    }, 1000);
    return () => {
      window.removeEventListener("sessionexpired", expire);
      clearInterval(timer);
    };
  }, []);
  useEffect(() => {
    if (pathname === "/reset-password" && user) clear();
  }, [pathname, user]);
  if (user && pathname !== "/reset-password")
    return (
      <Workspace
        role={user.role}
        logout={() => {
          void api.logout().catch(() => {});
          clear();
        }}
      />
    );
  if (
    !["/login", "/register", "/forgot-password", "/reset-password"].includes(
      pathname,
    )
  )
    return <Navigate replace to="/login" />;
  return (
    <Auth
      key={pathname}
      expired={expired}
      onLogin={(value) => {
        cache.clear();
        sessionStorage.setItem("mc.access", value);
        set(identity(value));
        setExpired(false);
      }}
    />
  );
}

createRoot(document.getElementById("root")!).render(
  <QueryClientProvider client={cache}>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </QueryClientProvider>,
);

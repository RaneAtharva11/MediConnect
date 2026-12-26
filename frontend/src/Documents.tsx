import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { Download, FileText, Upload } from "lucide-react";
import { api, useData, type Visit } from "./api";
import {
  calendar,
  day,
  Empty,
  ErrorBox,
  Header,
  Loader,
  Modal,
  Panel,
  person,
  Submit,
  time,
  title,
  useAction,
  useUser,
  useVisits,
} from "./ui";

const types = ["REPORT", "XRAY", "PRESCRIPTION", "OTHER"];
function Preview({ id, close }: { id: string; close: () => void }) {
  const info = useData(["file", id], () => api.file(id)),
    { busy, error, run } = useAction();
  const [url, set] = useState(""),
    [failed, fail] = useState(false);
  const doc = info.data;
  useEffect(() => {
    let live = true,
      source = "";
    set("");
    fail(false);
    if (doc)
      api
        .bytes(id, "preview")
        .then((blob) => {
          if (!live) return;
          source = URL.createObjectURL(
            new Blob([blob], { type: doc.mimeType }),
          );
          set(source);
        })
        .catch(() => {
          if (live) fail(true);
        });
    return () => {
      live = false;
      if (source) URL.revokeObjectURL(source);
    };
  }, [id, doc]);
  return (
    <Modal heading={doc?.documentName || "Medical document"} close={close}>
      <div className="stack">
        <ErrorBox error={info.error || error} />
        {doc && (
          <>
            <p>
              {title(doc.documentType)} · {calendar(doc.uploadedAt)} ·{" "}
              {time(doc.uploadedAt)} · {Math.ceil(doc.fileSize / 1024)} KB
            </p>
            <button
              disabled={busy}
              onClick={() =>
                void run(async () => {
                  const link = document.createElement("a");
                  link.href = URL.createObjectURL(
                    await api.bytes(id, "download"),
                  );
                  link.download = doc.documentName;
                  link.click();
                  setTimeout(() => URL.revokeObjectURL(link.href), 10000);
                }, false)
              }
            >
              <Download />
              Download
            </button>
          </>
        )}
        {failed ? (
          <p>Preview unavailable. Try downloading the file.</p>
        ) : url && doc ? (
          doc.mimeType === "application/pdf" ? (
            <iframe className="preview" title={doc.documentName} src={url} />
          ) : (
            <img className="preview" alt={doc.documentName} src={url} />
          )
        ) : (
          !info.error && <Loader />
        )}
      </div>
    </Modal>
  );
}
function UploadForm({ visit, close }: { visit?: Visit; close: () => void }) {
  const { role, notify } = useUser(),
    visits = useVisits(),
    { busy, run, error, setError } = useAction();
  return (
    <Modal heading="Upload document" close={close}>
      <form
        className="stack"
        onSubmit={(e) => {
          e.preventDefault();
          const body = new FormData(e.currentTarget),
            file = body.get("file") as File;
          if (!file.size || file.size > 5 * 1024 * 1024) {
            setError("Choose a non-empty file up to 5 MiB.");
            return;
          }
          if (visit) body.set("appointmentId", visit.appointmentId);
          if (!body.get("appointmentId")) body.delete("appointmentId");
          void run(async () => {
            await api.upload(
              body,
              role === "doctor" ? visit!.patientId : undefined,
            );
            close();
            notify("Document uploaded");
          });
        }}
      >
        <label>
          Choose a file
          <input
            type="file"
            name="file"
            accept=".png,.jpeg,.jpg,.pdf"
            required
          />
        </label>
        <p>PDF, JPEG or PNG up to 5 MiB</p>
        <label>
          Document type
          <select name="documentType">
            {types.map((t) => (
              <option value={t} key={t}>
                {title(t)}
              </option>
            ))}
          </select>
        </label>
        {visit ? (
          <p>
            Shared with {person(visit, role)} for {calendar(visit.startAt)}.
          </p>
        ) : (
          <label>
            Share with a doctor
            <select name="appointmentId">
              <option value="">Keep private</option>
              {visits.data
                ?.filter((v) => ["CONFIRMED", "COMPLETED"].includes(v.status))
                .map((v) => (
                  <option key={v.appointmentId} value={v.appointmentId}>
                    {person(v, role)} · {calendar(v.startAt)} ·{" "}
                    {time(v.startAt)}
                  </option>
                ))}
            </select>
          </label>
        )}
        <ErrorBox error={error} />
        <Submit busy={busy}>Upload file</Submit>
      </form>
    </Modal>
  );
}
export function Documents({ visit }: { visit?: Visit }) {
  const { role, me } = useUser(),
    id = role === "doctor" ? visit!.appointmentId : undefined;
  const files = useData(["files", id], () => api.files(id), true, 30000);
  const [params, set] = useSearchParams(),
    file = params.get("file"),
    [type, filter] = useState(""),
    [date, onDate] = useState("");
  const close = () => set({}, { replace: true });
  const upload = (
    <button onClick={() => set({ upload: "1" })}>
      <Upload />
      Upload document
    </button>
  );
  const list = files.data?.filter(
    (f) =>
      (!visit || f.appointmentId === visit.appointmentId) &&
      (!type || type === f.documentType) &&
      (!date || date === day(f.uploadedAt)),
  );
  return (
    <>
      {!visit && (
        <Header
          heading="Medical records"
          sub="Manage your reports and documents."
        >
          {upload}
        </Header>
      )}
      <Panel heading={visit ? "Shared documents" : undefined} action={upload}>
        {!visit && (
          <div className="actions filters">
            <select
              aria-label="Filter by document type"
              value={type}
              onChange={(e) => filter(e.target.value)}
            >
              <option value="">All types</option>
              {types.map((t) => (
                <option key={t} value={t}>
                  {title(t)}
                </option>
              ))}
            </select>
            <input
              type="date"
              aria-label="Upload date"
              value={date}
              onChange={(e) => onDate(e.target.value)}
            />
          </div>
        )}
        <ErrorBox error={files.error} />
        {files.isLoading ? (
          <Loader />
        ) : list?.length ? (
          list.map((f) => (
            <button
              className="row quiet"
              onClick={() => set({ file: f.id })}
              key={f.id}
            >
              <span className="icon">
                <FileText />
              </span>
              <div className="grow">
                <strong>{f.documentName}</strong>
                <p>
                  {title(f.documentType)} · {calendar(f.uploadedAt)} ·{" "}
                  {f.uploadedBy === me.id
                    ? "You"
                    : role === "doctor"
                      ? "Patient"
                      : "Doctor"}
                </p>
              </div>
              <span className="muted">
                {f.appointmentId ? "Shared" : "Private"}
              </span>
            </button>
          ))
        ) : (
          <Empty icon={FileText}>No documents here yet</Empty>
        )}
      </Panel>
      {params.has("upload") && <UploadForm visit={visit} close={close} />}
      {file && <Preview key={file} id={file} close={close} />}
    </>
  );
}

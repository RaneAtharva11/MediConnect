import { useState } from "react";
import { Plus, Pencil, Trash2, Check, ShieldCheck } from "lucide-react";
import { api, useData, type Account, type Allergy, type Doctor } from "./api";
import {
  Avatar,
  Header,
  Field,
  Submit,
  Panel,
  Loader,
  Modal,
  Tag,
  useAction,
  useUser,
  values,
  dateInput,
  ErrorBox,
} from "./ui";

export function Profile() {
  const { me, role } = useUser();
  const profile = useData(["profile"], api.profile, role === "doctor");
  return (
    <>
      <Header heading="My profile" sub="Keep your information up to date." />
      <div className="row panel mb-5">
        <Avatar name={me.fullName} />
        <div className="grow">
          <h2>{me.fullName}</h2>
          <p>{me.email}</p>
        </div>
        <Tag status={profile.data?.verificationStatus || me.role} />
      </div>
      <div className="columns">
        {role === "patient" ? (
          <>
            <Personal me={me} />
            <Allergies />
          </>
        ) : profile.data ? (
          <>
            <Professional doctor={profile.data} />
            <Specialties doctor={profile.data} />
          </>
        ) : profile.error ? (
          <ErrorBox error={profile.error} />
        ) : (
          <Loader />
        )}
      </div>
    </>
  );
}
function Personal({ me }: { me: Account }) {
  const { run, busy, error } = useAction(),
    { notify } = useUser();
  return (
    <Panel heading="Personal details">
      <form
        className="stack"
        onSubmit={(e) => {
          const data = values(e);
          void run(async () => {
            await api.updatePatient({
              ...data,
              dateOfBirth: data.dateOfBirth || undefined,
            });
            notify("Profile saved");
          });
        }}
      >
        <Field
          label="Full name"
          name="fullName"
          required
          maxLength={120}
          initial={me.fullName}
        />
        <div className="fields">
          <Field
            label="Phone"
            type="tel"
            name="phone"
            maxLength={20}
            initial={me.phone}
          />
          <Field
            label="Date of birth"
            name="dateOfBirth"
            type="date"
            max={dateInput()}
            initial={me.dateOfBirth}
          />
          <Field
            label="Gender"
            name="gender"
            maxLength={30}
            initial={me.gender}
          />
          <Field
            label="Blood group"
            name="bloodGroup"
            maxLength={5}
            initial={me.bloodGroup}
          />
        </div>
        <Field
          label="Address"
          name="address"
          type="area"
          maxLength={1000}
          initial={me.address}
        />
        <h3>Emergency contact</h3>
        <div className="fields">
          <Field
            label="Name"
            name="emergencyContactName"
            maxLength={120}
            initial={me.emergencyContactName}
          />
          <Field
            label="Contact number"
            name="emergencyContactPhone"
            maxLength={20}
            initial={me.emergencyContactPhone}
          />
        </div>
        <ErrorBox error={error} />
        <Submit busy={busy}>Save changes</Submit>
      </form>
    </Panel>
  );
}
function Professional({ doctor: d }: { doctor: Doctor }) {
  const { run, busy, error } = useAction(),
    { notify } = useUser();
  return (
    <Panel heading="Professional details">
      <form
        className="stack"
        onSubmit={(e) => {
          const b = values(e);
          void run(async () => {
            await api.updateDoctor({
              ...b,
              experienceYears: Number(b.experienceYears),
              consultationFee: Number(b.consultationFee),
            });
            notify("Profile saved");
          });
        }}
      >
        <Field
          label="Qualification"
          name="qualification"
          required
          maxLength={150}
          initial={d.qualification}
        />
        <div className="fields">
          <Field
            label="Years of experience"
            type="number"
            min={0}
            name="experienceYears"
            required
            initial={d.experienceYears}
          />
          <Field
            label="Consultation fee (₹)"
            type="number"
            min={0}
            step="0.01"
            name="consultationFee"
            required
            initial={d.consultationFee}
          />
        </div>
        <Field
          label="About you"
          name="bio"
          type="area"
          maxLength={4000}
          initial={d.bio}
        />
        <ErrorBox error={error} />
        <Submit busy={busy}>Save changes</Submit>
      </form>
      <div className="notice mt-5">
        <ShieldCheck className="inline-block" size={18} /> Verification is
        managed independently. Only verified profiles appear to patients.
      </div>
    </Panel>
  );
}
function Specialties({ doctor }: { doctor: Doctor }) {
  const list = useData(["specialties"], api.specialties),
    { run, busy, error } = useAction();
  return (
    <Panel heading="Specializations">
      <p>Select the specialties you practise. Changes save automatically.</p>
      <div className="stack mt-5">
        {list.data?.map((s) => {
          const selected = doctor.specializations.some((x) => x.id === s.id);
          return (
            <button
              key={s.id}
              className={"between " + (selected ? "soft" : "outline")}
              aria-pressed={selected}
              disabled={busy}
              onClick={() => run(() => api.link(s.id, !selected))}
            >
              {s.name}
              {selected ? <Check /> : <Plus />}
            </button>
          );
        })}
      </div>
      <ErrorBox error={error || list.error} />
    </Panel>
  );
}
function Allergies() {
  const list = useData(["allergies"], api.allergies);
  const [edit, set] = useState<Partial<Allergy> | null>(null);
  const { run, error, busy, setError } = useAction();
  return (
    <Panel
      heading="Allergies"
      action={
        <button
          className="soft small"
          onClick={() => {
            setError("");
            set({});
          }}
        >
          <Plus /> Add allergy
        </button>
      }
    >
      {!list.data?.length && <p>No allergies recorded.</p>}
      {list.data?.map((a) => (
        <div className="row" key={a.id}>
          <div className="grow">
            <strong>{a.allergen}</strong>
            <p>{a.reaction}</p>
            <small>{a.severity}</small>
          </div>
          <button
            className="square quiet"
            aria-label="Edit allergy"
            onClick={() => {
              setError("");
              set(a);
            }}
          >
            <Pencil />
          </button>
          <button
            aria-label="Delete allergy"
            className="square quiet danger"
            onClick={() => {
              if (confirm("Remove this allergy from your profile?"))
                void run(() => api.removeAllergy(a.id));
            }}
          >
            <Trash2 />
          </button>
        </div>
      ))}
      <ErrorBox error={list.error || (!edit && error)} />
      {edit && (
        <Modal
          heading={edit.id ? "Edit allergy" : "Add allergy"}
          close={() => set(null)}
        >
          <form
            className="stack"
            onSubmit={(e) => {
              const data = values(e);
              void run(async () => {
                await api.saveAllergy(data, edit.id);
                set(null);
              });
            }}
          >
            <Field
              label="Allergen"
              name="allergen"
              required
              maxLength={150}
              initial={edit.allergen}
            />
            <Field
              label="Reaction"
              name="reaction"
              type="area"
              initial={edit.reaction}
            />
            <label>
              Severity
              <select name="severity" defaultValue={edit.severity || "UNKNOWN"}>
                {["UNKNOWN", "MILD", "MODERATE", "SEVERE"].map((x) => (
                  <option key={x}>{x}</option>
                ))}
              </select>
            </label>
            <ErrorBox error={error} />
            <Submit busy={busy}>Save allergy</Submit>
          </form>
        </Modal>
      )}
    </Panel>
  );
}

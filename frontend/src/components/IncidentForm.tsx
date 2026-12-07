import type { ChangeEvent, FormEvent } from 'react';

interface IncidentFormProps {
  title: string;
  description: string;
  submitting: boolean;
  canSubmit: boolean;
  onTitleChange: (event: ChangeEvent<HTMLInputElement>) => void;
  onDescriptionChange: (event: ChangeEvent<HTMLTextAreaElement>) => void;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
}

export function IncidentForm(props: IncidentFormProps) {
  return (
    <form className="incident-form" onSubmit={props.onSubmit} aria-labelledby="incident-form-heading">
      <h2 id="incident-form-heading" className="incident-form__heading">
        Report an incident
      </h2>
      <label className="incident-form__label" htmlFor="incident-title">
        Title
      </label>
      <input
        id="incident-title"
        className="incident-form__input"
        type="text"
        value={props.title}
        onChange={props.onTitleChange}
        maxLength={200}
        required
      />
      <label className="incident-form__label" htmlFor="incident-description">
        Description
      </label>
      <textarea
        id="incident-description"
        className="incident-form__input incident-form__textarea"
        value={props.description}
        onChange={props.onDescriptionChange}
        rows={4}
        required
      />
      <button type="submit" className="incident-form__submit" disabled={!props.canSubmit}>
        {props.submitting ? 'Classifying…' : 'Submit incident'}
      </button>
    </form>
  );
}

import { useCallback, useState, type ChangeEvent, type FormEvent } from 'react';
import type { IncidentRequest } from '../models/incident';

export interface UseIncidentForm {
  title: string;
  description: string;
  submitting: boolean;
  canSubmit: boolean;
  onTitleChange: (event: ChangeEvent<HTMLInputElement>) => void;
  onDescriptionChange: (event: ChangeEvent<HTMLTextAreaElement>) => void;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
}

/** Holds the new-incident form fields; clears them after a successful submit. */
export function useIncidentForm(submit: (request: IncidentRequest) => Promise<boolean>): UseIncidentForm {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const canSubmit = !submitting && title.trim() !== '' && description.trim() !== '';

  const onTitleChange = useCallback((event: ChangeEvent<HTMLInputElement>) => {
    setTitle(event.target.value);
  }, []);

  const onDescriptionChange = useCallback((event: ChangeEvent<HTMLTextAreaElement>) => {
    setDescription(event.target.value);
  }, []);

  const onSubmit = useCallback(
    (event: FormEvent<HTMLFormElement>) => {
      event.preventDefault();
      if (!canSubmit) return;
      setSubmitting(true);
      void submit({ title: title.trim(), description: description.trim() })
        .then((ok) => {
          if (ok) {
            setTitle('');
            setDescription('');
          }
        })
        .finally(() => setSubmitting(false));
    },
    [canSubmit, submit, title, description],
  );

  return { title, description, submitting, canSubmit, onTitleChange, onDescriptionChange, onSubmit };
}

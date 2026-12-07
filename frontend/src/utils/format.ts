import { CATEGORIES, type Category, type Incident, type IncidentView } from '../models/incident';

const dateTimeFormat = new Intl.DateTimeFormat('en-GB', {
  dateStyle: 'medium',
  timeStyle: 'short',
});

/** Formats an ISO timestamp for display; returns the input when it cannot be parsed. */
export function formatDateTime(iso: string): string {
  const date = new Date(iso);
  return Number.isNaN(date.getTime()) ? iso : dateTimeFormat.format(date);
}

/** Formats a 0..1 fraction as a whole percentage, e.g. 0.8123 -> "81%". */
export function formatPercent(fraction: number): string {
  return `${Math.round(fraction * 100)}%`;
}

/** Maps a category to a known value, falling back to UNCLASSIFIED. */
export function toCategory(value: string): Category {
  const upper = value.toUpperCase();
  return CATEGORIES.find((category) => category === upper) ?? 'UNCLASSIFIED';
}

/** BEM modifier class for the category chip, e.g. "chip--database". */
export function categoryModifier(value: string): string {
  return `chip--${toCategory(value).toLowerCase()}`;
}

/** Prepares an incident for display. */
export function toIncidentView(incident: Incident): IncidentView {
  return {
    id: incident.id,
    title: incident.title,
    description: incident.description,
    categoryLabel: toCategory(incident.category),
    categoryModifier: categoryModifier(incident.category),
    confidenceText: formatPercent(incident.confidence),
    modelVersion: incident.modelVersion,
    createdAtIso: incident.createdAt,
    createdAtText: formatDateTime(incident.createdAt),
  };
}

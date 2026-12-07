import type { IncidentView } from '../models/incident';
import { IncidentItem } from './IncidentItem';

interface IncidentListProps {
  items: IncidentView[];
  loading: boolean;
  isEmpty: boolean;
  deletingId: number | null;
  onDelete: (id: number) => void;
}

export function IncidentList({ items, loading, isEmpty, deletingId, onDelete }: IncidentListProps) {
  return (
    <section className="incident-list" aria-labelledby="incident-list-heading" aria-busy={loading}>
      <h2 id="incident-list-heading" className="incident-list__heading">
        Incidents
      </h2>
      {loading && <p className="incident-list__status">Loading incidents…</p>}
      {isEmpty && <p className="incident-list__status">No incidents yet.</p>}
      <ul className="incident-list__items">
        {items.map((item) => (
          <IncidentItem key={item.id} item={item} deleting={deletingId === item.id} onDelete={onDelete} />
        ))}
      </ul>
    </section>
  );
}

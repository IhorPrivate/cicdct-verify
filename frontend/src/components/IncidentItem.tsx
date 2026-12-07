import type { IncidentView } from '../models/incident';

interface IncidentItemProps {
  item: IncidentView;
  deleting: boolean;
  onDelete: (id: number) => void;
}

export function IncidentItem({ item, deleting, onDelete }: IncidentItemProps) {
  return (
    <li className="incident-item">
      <div className="incident-item__header">
        <span className={`chip ${item.categoryModifier}`}>{item.categoryLabel}</span>
        <h3 className="incident-item__title">{item.title}</h3>
      </div>
      <p className="incident-item__description">{item.description}</p>
      <dl className="incident-item__meta">
        <div>
          <dt>Confidence</dt>
          <dd>{item.confidenceText}</dd>
        </div>
        <div>
          <dt>Model</dt>
          <dd>{item.modelVersion}</dd>
        </div>
        <div>
          <dt>Created</dt>
          <dd>
            <time dateTime={item.createdAtIso}>{item.createdAtText}</time>
          </dd>
        </div>
      </dl>
      <button
        type="button"
        className="incident-item__delete"
        onClick={() => onDelete(item.id)}
        disabled={deleting}
        aria-label={`Delete incident ${item.title}`}
      >
        {deleting ? 'Deleting…' : 'Delete'}
      </button>
    </li>
  );
}

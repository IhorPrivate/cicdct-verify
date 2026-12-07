import type { ModelBadgeView } from '../models/incident';

interface ModelBadgeProps {
  model: ModelBadgeView;
}

export function ModelBadge({ model }: ModelBadgeProps) {
  return (
    <span className={model.available ? 'model-badge' : 'model-badge model-badge--unavailable'} aria-live="polite">
      {model.text}
    </span>
  );
}

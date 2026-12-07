import { ErrorBanner } from './components/ErrorBanner';
import { IncidentForm } from './components/IncidentForm';
import { IncidentList } from './components/IncidentList';
import { ModelBadge } from './components/ModelBadge';
import { useIncidentForm } from './hooks/useIncidentForm';
import { useIncidents } from './hooks/useIncidents';
import { useModelInfo } from './hooks/useModelInfo';

export function App() {
  const model = useModelInfo();
  const incidents = useIncidents();
  const form = useIncidentForm(incidents.create);

  return (
    <div className="app">
      <header className="app__header">
        <h1 className="app__title">Incident Triage</h1>
        <ModelBadge model={model} />
      </header>
      <main className="app__main">
        {incidents.error && <ErrorBanner message={incidents.error} onDismiss={incidents.dismissError} />}
        <IncidentForm {...form} />
        <IncidentList
          items={incidents.items}
          loading={incidents.loading}
          isEmpty={incidents.isEmpty}
          deletingId={incidents.deletingId}
          onDelete={incidents.remove}
        />
      </main>
    </div>
  );
}

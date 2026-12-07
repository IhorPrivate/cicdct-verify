import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './App';
import { AppConfigProvider } from './context/AppConfigContext';
import './styles/main.scss';

const container = document.getElementById('root');
if (!container) {
  throw new Error('Root element #root not found');
}

createRoot(container).render(
  <StrictMode>
    <AppConfigProvider apiBaseUrl="/api">
      <App />
    </AppConfigProvider>
  </StrictMode>,
);

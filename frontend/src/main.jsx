import { createRoot } from 'react-dom/client';
import App from './App.jsx';
import { ApiProvider } from './api.jsx';
import './styles.css';

createRoot(document.getElementById('root')).render(
  <ApiProvider>
    <App />
  </ApiProvider>,
);

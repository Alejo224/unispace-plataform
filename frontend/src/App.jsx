import { BrowserRouter, NavLink, Navigate, Route, Routes } from 'react-router-dom';
import Pagina from './Pagina';
import { recursos } from './config';

export default function App() {
  return (
    <BrowserRouter>
      <nav>
        <strong>UniSpace</strong>
        {Object.entries(recursos).map(([k, r]) => <NavLink key={k} to={`/${k}`}>{r.titulo}</NavLink>)}
      </nav>
      <Routes>
        {Object.entries(recursos).map(([k, r]) => (
          <Route key={k} path={`/${k}`} element={<Pagina key={k} recurso={k} {...r} />} />
        ))}
        <Route path="*" element={<Navigate to="/bookings" />} />
      </Routes>
    </BrowserRouter>
  );
}

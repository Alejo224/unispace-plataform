import { useCallback, useEffect, useState } from 'react';

async function pedir(url, opciones) {
  const res = await fetch(url, opciones);
  const data = await res.json().catch(() => null);
  if (!res.ok) throw new Error(data?.message || `Error ${res.status}`);
  return data;
}

export default function Pagina({ recurso, titulo, campos }) {
  const [filas, setFilas] = useState([]);
  const [error, setError] = useState('');
  const url = `/api/${recurso}`;

  const cargar = useCallback(() => {
    pedir(url)
      .then((d) => { setFilas(d ?? []); setError(''); })
      .catch((e) => setError(e.message));
  }, [url]);

  useEffect(() => { cargar(); }, [cargar]);

  async function guardar(e) {
    e.preventDefault();
    const form = e.currentTarget;
    const datos = Object.fromEntries(new FormData(form));
    campos.forEach((c) => {
      if (datos[c.key] === '') datos[c.key] = null;
      else if (c.type === 'number') datos[c.key] = Number(datos[c.key]);
    });
    try {
      await pedir(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(datos),
      });
      form.reset();
      cargar();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <main>
      <h1>{titulo}</h1>
      {error && <p className="error">No se pudo completar: {error}</p>}
      <form onSubmit={guardar}>
        {campos.map((c) => (
          <label key={c.key}>
            {c.label}
            {c.opciones ? (
              <select name={c.key}>
                {c.opciones.map((o) => <option key={o}>{o}</option>)}
              </select>
            ) : (
              <input name={c.key} type={c.type || 'text'} required={!c.opcional} />
            )}
          </label>
        ))}
        <button>Registrar</button>
      </form>
      <div className="tabla">
        <table>
          <thead>
            <tr><th>ID</th>{campos.map((c) => <th key={c.key}>{c.label}</th>)}</tr>
          </thead>
          <tbody>
            {filas.map((f) => (
              <tr key={f.id}><td>{f.id}</td>{campos.map((c) => <td key={c.key}>{f[c.key]}</td>)}</tr>
            ))}
          </tbody>
        </table>
        {!filas.length && <p>Aún no hay registros.</p>}
      </div>
    </main>
  );
}

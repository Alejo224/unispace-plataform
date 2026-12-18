import { useCallback, useEffect, useState } from 'react';

async function pedir(url, opciones) {
  const res = await fetch(url, opciones);
  const data = await res.json().catch(() => null);
  if (!res.ok) throw new Error(data?.message || `Error ${res.status}`);
  return data;
}

function valorInicial(campo, fila) {
  const v = fila?.[campo.key];
  if (v === null || v === undefined) return '';
  if (campo.type === 'datetime-local') return String(v).slice(0, 16);
  return v;
}

export default function Pagina({ recurso, titulo, campos, extra = [], editar, eliminar }) {
  const [filas, setFilas] = useState([]);
  const [error, setError] = useState('');
  const [editando, setEditando] = useState(null);
  const url = `/api/${recurso}`;
  const camposForm = editando ? campos.filter((c) => !c.soloCrear) : campos;
  const columnas = [...campos, ...extra];

  const cargar = useCallback(() => {
    pedir(url)
      .then((d) => { setFilas(d ?? []); setError(''); })
      .catch((e) => setError(e.message));
  }, [url]);

  useEffect(() => { cargar(); }, [cargar]);

  async function guardar(e) {
    e.preventDefault();
    const datos = Object.fromEntries(new FormData(e.currentTarget));
    camposForm.forEach((c) => {
      if (datos[c.key] === '') datos[c.key] = null;
      else if (c.type === 'number') datos[c.key] = Number(datos[c.key]);
    });
    try {
      await pedir(editando ? `${url}/${editando.id}` : url, {
        method: editando ? 'PUT' : 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(datos),
      });
      setEditando(null);
      e.currentTarget.reset();
      cargar();
    } catch (err) {
      setError(err.message);
    }
  }

  async function quitar(fila) {
    if (!window.confirm(`¿${eliminar} el registro ${fila.id}?`)) return;
    try {
      await pedir(`${url}/${fila.id}`, { method: 'DELETE' });
      if (editando?.id === fila.id) setEditando(null);
      cargar();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <main>
      <h1>{titulo}</h1>
      {error && <p className="error">No se pudo completar: {error}</p>}
      <form key={editando?.id ?? 'nuevo'} onSubmit={guardar}>
        {editando && <p className="editando">Editando registro {editando.id}</p>}
        {camposForm.map((c) => (
          <label key={c.key}>
            {c.label}
            {c.opciones ? (
              <select name={c.key} defaultValue={valorInicial(c, editando) || c.opciones[0]}>
                {c.opciones.map((o) => <option key={o}>{o}</option>)}
              </select>
            ) : (
              <input
                name={c.key}
                type={c.type || 'text'}
                required={!c.opcional}
                defaultValue={valorInicial(c, editando)}
              />
            )}
          </label>
        ))}
        <button>{editando ? 'Guardar cambios' : 'Registrar'}</button>
        {editando && (
          <button type="button" className="secundario" onClick={() => setEditando(null)}>
            Cancelar edición
          </button>
        )}
      </form>
      <div className="tabla">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              {columnas.map((c) => <th key={c.key}>{c.label}</th>)}
              {(editar || eliminar) && <th>Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {filas.map((f) => (
              <tr key={f.id}>
                <td>{f.id}</td>
                {columnas.map((c) => <td key={c.key}>{f[c.key]}</td>)}
                {(editar || eliminar) && (
                  <td className="acciones">
                    {editar && <button type="button" onClick={() => { setError(''); setEditando(f); }}>Editar</button>}
                    {eliminar && <button type="button" className="peligro" onClick={() => quitar(f)}>{eliminar}</button>}
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
        {!filas.length && <p>Aún no hay registros.</p>}
      </div>
    </main>
  );
}

import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { api } from "../api/client.js";
import BarraNavegacion from "../components/BarraNavegacion.jsx";
import { formatoCLP } from "../utils/formato.js";
import "./Metas.css";

const SUGERENCIAS = [
  { nombre: "Fondo de emergencia", icono: "🛟" },
  { nombre: "Vacaciones", icono: "✈️" },
  { nombre: "Celular o computador", icono: "💻" },
  { nombre: "Auto", icono: "🚗" },
  { nombre: "Estudios", icono: "🎓" },
  { nombre: "Pie de una casa", icono: "🏠" },
  { nombre: "Un regalo", icono: "🎁" },
];
const ICONOS = ["🎯", "🛟", "✈️", "🏠", "🚗", "🎓", "💻", "🎁", "💍", "🏖️"];

const pad = (n) => String(n).padStart(2, "0");
function hoy() {
  const d = new Date();
  return { mes: d.getMonth() + 1, anio: d.getFullYear(), iso: `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}` };
}
function manianaISO() {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}
function fechaCorta(iso) {
  if (!iso) return "";
  const [a, m, d] = iso.split("-");
  return `${d}/${m}/${a}`;
}

const FORM_VACIO = { nombre: "", montoObjetivo: "", fechaLimite: "", icono: "🎯" };

export default function Metas() {
  const navigate = useNavigate();
  const usuario = JSON.parse(localStorage.getItem("fb_user") || "{}");
  const { mes, anio, iso } = hoy();

  const [datos, setDatos] = useState(null);
  const [error, setError] = useState("");
  const [cargando, setCargando] = useState(true);
  const [ocupado, setOcupado] = useState(false);
  const [mostrarForm, setMostrarForm] = useState(false);
  const [form, setForm] = useState(FORM_VACIO);
  const [accion, setAccion] = useState(null); // { id, tipo: "aporte" | "retiro", monto }

  async function cargar() {
    try {
      setDatos(await api.obtenerMetas(mes, anio));
      setError("");
    } catch (err) {
      setError(err.message || "No se pudieron cargar tus metas");
    } finally {
      setCargando(false);
    }
  }

  useEffect(() => {
    if (!usuario.id) {
      navigate("/login");
      return;
    }
    cargar();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function ejecutar(fn) {
    setOcupado(true);
    setError("");
    try {
      await fn();
      await cargar();
      return true;
    } catch (err) {
      setError(err.message || "No se pudo completar la acción");
      return false;
    } finally {
      setOcupado(false);
    }
  }

  async function crearMeta(e) {
    e.preventDefault();
    const ok = await ejecutar(() =>
      api.crearMeta({
        nombre: form.nombre.trim(),
        montoObjetivo: Number(form.montoObjetivo),
        fechaLimite: form.fechaLimite || null,
        icono: form.icono,
      })
    );
    if (ok) {
      setForm(FORM_VACIO);
      setMostrarForm(false);
    }
  }

  async function confirmarAccion(e) {
    e.preventDefault();
    if (!accion) return;
    const monto = Number(accion.monto);
    const ok = await ejecutar(() =>
      accion.tipo === "aporte" ? api.aportarMeta(accion.id, monto, iso) : api.retirarMeta(accion.id, monto)
    );
    if (ok) setAccion(null);
  }

  async function eliminar(meta) {
    const texto = `¿Eliminar la meta «${meta.nombre}»? El dinero que aportaste volverá a quedar libre en tu mes.`;
    if (!window.confirm(texto)) return;
    await ejecutar(() => api.eliminarMeta(meta.id));
  }

  if (cargando) {
    return (
      <>
        <BarraNavegacion paginaActiva="metas" />
        <div className="contenedor-dashboard">
          <p>Cargando tus metas...</p>
        </div>
      </>
    );
  }

  const metas = datos?.metas || [];
  const libre = Number(datos?.libreEsteMes || 0);
  const ahorroMes = Number(datos?.ahorroEstimadoMes || 0);
  const aportes = Number(datos?.aportesDelMes || 0);
  const totalAhorrado = Number(datos?.totalAhorradoEnMetas || 0);

  function abrirAccion(meta, tipo) {
    let monto = "";
    if (tipo === "aporte") {
      const tope = Math.min(libre, Number(meta.falta));
      const sugerido = meta.aporteMensualSugerido ? Number(meta.aporteMensualSugerido) : 0;
      monto = String(Math.max(0, Math.floor(sugerido > 0 ? Math.min(sugerido, tope) : 0)) || "");
    }
    setAccion({ id: meta.id, tipo, monto });
    setError("");
  }

  return (
    <>
      <BarraNavegacion paginaActiva="metas" />
      <div className="contenedor-dashboard">
        <header className="encabezado-dashboard">
          <h1>Metas de ahorro</h1>
          <p className="subtitulo">Aparta una parte de lo que te queda del mes para lo que te importa</p>
        </header>

        {error && <div className="mensaje-error">{error}</div>}

        <div className="metrica-hero meta-libre">
          <span className="etiqueta-metrica">Libre para destinar a metas este mes</span>
          <div className="valor-metrica">{formatoCLP(Math.max(libre, 0))}</div>
          <p className="nota-metrica">
            Ahorro estimado {formatoCLP(ahorroMes)} · Ya destinado {formatoCLP(aportes)}
          </p>
          {ahorroMes <= 0 && (
            <p className="nota-metrica">
              Registra tu ingreso y tus gastos del mes en Resumen para saber cuánto puedes destinar.
            </p>
          )}
        </div>

        <section className="tarjeta meta-nueva">
          <div className="meta-nueva-cabecera">
            <h2>{metas.length === 0 ? "Crea tu primera meta" : "Nueva meta"}</h2>
            {!mostrarForm && (
              <button type="button" className="boton-primario meta-btn" onClick={() => setMostrarForm(true)}>
                + Crear meta
              </button>
            )}
          </div>

          {mostrarForm && (
            <form onSubmit={crearMeta} className="meta-form">
              <div className="campo">
                <label htmlFor="meta-nombre">¿Para qué estás ahorrando?</label>
                <input
                  id="meta-nombre"
                  type="text"
                  maxLength={80}
                  value={form.nombre}
                  onChange={(e) => setForm({ ...form, nombre: e.target.value })}
                  placeholder="Ej: Vacaciones de verano"
                  required
                />
                <div className="meta-sugerencias" aria-label="Ideas de metas">
                  {SUGERENCIAS.map((s) => (
                    <button
                      key={s.nombre}
                      type="button"
                      className="meta-chip"
                      onClick={() => setForm({ ...form, nombre: s.nombre, icono: s.icono })}
                    >
                      {s.icono} {s.nombre}
                    </button>
                  ))}
                </div>
              </div>

              <div className="campo">
                <label htmlFor="meta-monto">Monto que quieres juntar ($)</label>
                <input
                  id="meta-monto"
                  type="number"
                  inputMode="numeric"
                  min="1"
                  step="1"
                  value={form.montoObjetivo}
                  onChange={(e) => setForm({ ...form, montoObjetivo: e.target.value })}
                  placeholder="Ej: 600000"
                  required
                />
              </div>

              <div className="campo">
                <label htmlFor="meta-fecha">¿Para cuándo? (opcional)</label>
                <input
                  id="meta-fecha"
                  type="date"
                  min={manianaISO()}
                  value={form.fechaLimite}
                  onChange={(e) => setForm({ ...form, fechaLimite: e.target.value })}
                />
                <small className="meta-ayuda">Con una fecha te decimos cuánto aportar cada mes.</small>
              </div>

              <div className="campo">
                <label>Ícono</label>
                <div className="meta-iconos" role="radiogroup" aria-label="Ícono de la meta">
                  {ICONOS.map((i) => (
                    <button
                      key={i}
                      type="button"
                      role="radio"
                      aria-checked={form.icono === i}
                      className={`meta-icono-op${form.icono === i ? " activo" : ""}`}
                      onClick={() => setForm({ ...form, icono: i })}
                    >
                      {i}
                    </button>
                  ))}
                </div>
              </div>

              <div className="meta-acciones">
                <button type="submit" className="boton-primario meta-btn" disabled={ocupado}>
                  {ocupado ? "Creando..." : "Crear meta"}
                </button>
                <button
                  type="button"
                  className="boton-secundario meta-btn"
                  onClick={() => {
                    setMostrarForm(false);
                    setForm(FORM_VACIO);
                  }}
                >
                  Cancelar
                </button>
              </div>
            </form>
          )}
        </section>

        {metas.length > 0 && (
          <section className="meta-lista" aria-label="Tus metas">
            <p className="meta-total">
              Llevas <strong>{formatoCLP(totalAhorrado)}</strong> ahorrados en {metas.length}{" "}
              {metas.length === 1 ? "meta" : "metas"}.
            </p>
            {metas.map((m) => {
              const abierta = accion && accion.id === m.id;
              return (
                <article key={m.id} className={`tarjeta meta-tarjeta${m.cumplida ? " cumplida" : ""}`}>
                  <div className="meta-cabecera">
                    <span className="meta-icono" aria-hidden="true">
                      {m.icono || "🎯"}
                    </span>
                    <div className="meta-titulo">
                      <h3>{m.nombre}</h3>
                      <span className="meta-montos">
                        {formatoCLP(m.ahorrado)} de {formatoCLP(m.montoObjetivo)}
                      </span>
                    </div>
                    <span className={`meta-porcentaje${m.cumplida ? " ok" : ""}`}>{m.porcentaje}%</span>
                  </div>

                  <div
                    className="meta-pista"
                    role="progressbar"
                    aria-valuemin={0}
                    aria-valuemax={100}
                    aria-valuenow={m.porcentaje}
                    aria-label={`Avance de ${m.nombre}`}
                  >
                    <span style={{ width: `${m.porcentaje}%` }} />
                  </div>

                  {m.cumplida ? (
                    <p className="meta-estado ok">¡Meta cumplida! 🎉 Ya puedes retirar el dinero para usarlo.</p>
                  ) : (
                    <p className="meta-estado">
                      Te faltan {formatoCLP(m.falta)}
                      {m.fechaLimite ? ` · Meta para el ${fechaCorta(m.fechaLimite)}` : ""}
                      {m.aporteMensualSugerido ? ` · Aporta cerca de ${formatoCLP(m.aporteMensualSugerido)} al mes` : ""}
                    </p>
                  )}

                  {abierta ? (
                    <form onSubmit={confirmarAccion} className="meta-panel">
                      <div className="campo">
                        <label htmlFor={`monto-${m.id}`}>
                          {accion.tipo === "aporte" ? "¿Cuánto quieres destinar? ($)" : "¿Cuánto quieres retirar? ($)"}
                        </label>
                        <input
                          id={`monto-${m.id}`}
                          type="number"
                          inputMode="numeric"
                          min="1"
                          step="1"
                          autoFocus
                          value={accion.monto}
                          onChange={(e) => setAccion({ ...accion, monto: e.target.value })}
                          required
                        />
                      </div>
                      {accion.tipo === "aporte" && (
                        <div className="meta-sugerencias">
                          {Math.min(libre, Number(m.falta)) > 0 && (
                            <button
                              type="button"
                              className="meta-chip"
                              onClick={() =>
                                setAccion({ ...accion, monto: String(Math.floor(Math.min(libre, Number(m.falta)))) })
                              }
                            >
                              Lo máximo posible ({formatoCLP(Math.min(libre, Number(m.falta)))})
                            </button>
                          )}
                          {m.aporteMensualSugerido && (
                            <button
                              type="button"
                              className="meta-chip"
                              onClick={() => setAccion({ ...accion, monto: String(m.aporteMensualSugerido) })}
                            >
                              Aporte sugerido ({formatoCLP(m.aporteMensualSugerido)})
                            </button>
                          )}
                        </div>
                      )}
                      {accion.tipo === "aporte" ? (
                        <p className="meta-ayuda">Se descuenta de lo que te queda libre este mes.</p>
                      ) : (
                        <p className="meta-ayuda">El dinero sale de la meta; no vuelve a tu libre del mes.</p>
                      )}
                      <div className="meta-acciones">
                        <button type="submit" className="boton-primario meta-btn" disabled={ocupado}>
                          {ocupado ? "Guardando..." : accion.tipo === "aporte" ? "Destinar" : "Retirar"}
                        </button>
                        <button type="button" className="boton-secundario meta-btn" onClick={() => setAccion(null)}>
                          Cancelar
                        </button>
                      </div>
                    </form>
                  ) : (
                    <div className="meta-acciones">
                      {!m.cumplida && (
                        <button type="button" className="boton-primario meta-btn" onClick={() => abrirAccion(m, "aporte")}>
                          Destinar dinero
                        </button>
                      )}
                      {Number(m.ahorrado) > 0 && (
                        <button type="button" className="boton-secundario meta-btn" onClick={() => abrirAccion(m, "retiro")}>
                          Retirar
                        </button>
                      )}
                      <button type="button" className="boton-secundario meta-btn meta-eliminar" onClick={() => eliminar(m)}>
                        Eliminar
                      </button>
                    </div>
                  )}
                </article>
              );
            })}
          </section>
        )}

        {metas.length === 0 && !mostrarForm && (
          <section className="tarjeta">
            <p className="estado-vacio">
              Todavía no tienes metas. Crea una (por ejemplo, un fondo de emergencia o unas vacaciones) y ve
              destinando una parte de lo que te queda cada mes.
            </p>
          </section>
        )}
      </div>
    </>
  );
}

const pool = require("../config/database");
const campos = `id, nombre, descripcion, precio, codigo, categoria, especie, duracion, observaciones`;
const convertir = fila => fila ? { ...fila, precio: Number(fila.precio) } : null;
const listar = async () => (await pool.query(`SELECT ${campos} FROM servicios ORDER BY id`)).rows.map(convertir);
const buscarPorId = async id => convertir((await pool.query(`SELECT ${campos} FROM servicios WHERE id = $1`, [id])).rows[0]);
const crear = async datos => convertir((await pool.query(`INSERT INTO servicios (nombre, descripcion, precio, codigo, categoria, especie, duracion, observaciones) VALUES ($1, $2, $3, $4, $5, $6, $7, $8) RETURNING ${campos}`, [datos.nombre ?? null, datos.descripcion ?? null, datos.precio ?? null, datos.codigo ?? null, datos.categoria ?? null, datos.especie ?? null, datos.duracion ?? null, datos.observaciones ?? null])).rows[0]);
const actualizar = async (id, datos) => convertir((await pool.query(`UPDATE servicios SET nombre = COALESCE($1, nombre),
         descripcion = COALESCE($2, descripcion),
         precio = COALESCE($3, precio),
         codigo = COALESCE($4, codigo),
         categoria = COALESCE($5, categoria),
         especie = COALESCE($6, especie),
         duracion = COALESCE($7, duracion),
         observaciones = COALESCE($8, observaciones) WHERE id = $9 RETURNING ${campos}`, [datos.nombre ?? null, datos.descripcion ?? null, datos.precio ?? null, datos.codigo ?? null, datos.categoria ?? null, datos.especie ?? null, datos.duracion ?? null, datos.observaciones ?? null, id])).rows[0]);
const eliminar = async id => (await pool.query("DELETE FROM servicios WHERE id = $1 RETURNING id", [id])).rowCount > 0;
module.exports = { listar, buscarPorId, crear, actualizar, eliminar };

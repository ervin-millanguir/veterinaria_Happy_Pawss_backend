const pool = require("../config/database");
const campos = `id, nombre, precio, stock, codigo, categoria, principio_activo AS "principioActivo", presentacion, especie`;
const convertir = fila => fila ? { ...fila, precio: Number(fila.precio) } : null;
const listar = async () => (await pool.query(`SELECT ${campos} FROM productos ORDER BY id`)).rows.map(convertir);
const buscarPorId = async id => convertir((await pool.query(`SELECT ${campos} FROM productos WHERE id = $1`, [id])).rows[0]);
const crear = async datos => convertir((await pool.query(`INSERT INTO productos (nombre, precio, stock, codigo, categoria, principio_activo, presentacion, especie) VALUES ($1, $2, $3, $4, $5, $6, $7, $8) RETURNING ${campos}`, [datos.nombre ?? null, datos.precio ?? null, datos.stock ?? null, datos.codigo ?? null, datos.categoria ?? null, datos.principioActivo ?? null, datos.presentacion ?? null, datos.especie ?? null])).rows[0]);
const actualizar = async (id, datos) => convertir((await pool.query(`UPDATE productos SET nombre = COALESCE($1, nombre),
         precio = COALESCE($2, precio),
         stock = COALESCE($3, stock),
         codigo = COALESCE($4, codigo),
         categoria = COALESCE($5, categoria),
         principio_activo = COALESCE($6, principio_activo),
         presentacion = COALESCE($7, presentacion),
         especie = COALESCE($8, especie) WHERE id = $9 RETURNING ${campos}`, [datos.nombre ?? null, datos.precio ?? null, datos.stock ?? null, datos.codigo ?? null, datos.categoria ?? null, datos.principioActivo ?? null, datos.presentacion ?? null, datos.especie ?? null, id])).rows[0]);
const eliminar = async id => (await pool.query("DELETE FROM productos WHERE id = $1 RETURNING id", [id])).rowCount > 0;
module.exports = { listar, buscarPorId, crear, actualizar, eliminar };

/// <reference path="../types/sql.js.d.ts" />
import initSqlJs, { Database as SqlJsDatabase } from 'sql.js'
import fs from 'fs'
import path from 'path'

const DB_PATH = path.join(__dirname, '..', '..', 'data.db')

let db: SqlJsDatabase
let lastId = 0

/** Initialize SQLite database (load from disk or create new) */
export async function initDatabase(): Promise<SqlJsDatabase> {
  const SQL = await initSqlJs()

  if (fs.existsSync(DB_PATH)) {
    const buffer = fs.readFileSync(DB_PATH)
    db = new SQL.Database(buffer)
  } else {
    db = new SQL.Database()
  }

  // Enable WAL mode for better concurrent performance
  db.run('PRAGMA journal_mode=WAL')
  // Enable foreign keys
  db.run('PRAGMA foreign_keys=ON')

  return db
}

/** Get the database instance */
export function getDb(): SqlJsDatabase {
  if (!db) throw new Error('Database not initialized. Call initDatabase() first.')
  return db
}

/** Persist database to disk */
export function saveDb(): void {
  if (!db) return
  const data = db.export()
  const buffer = Buffer.from(data)
  fs.writeFileSync(DB_PATH, buffer)
}

/** Run a query that returns rows */
export function queryAll(sql: string, params: any[] = []): any[] {
  const stmt = getDb().prepare(sql)
  stmt.bind(params)
  const rows: any[] = []
  while (stmt.step()) {
    rows.push(stmt.getAsObject())
  }
  stmt.free()
  return rows
}

/** Run a query that returns a single row */
export function queryOne(sql: string, params: any[] = []): any | null {
  const rows = queryAll(sql, params)
  return rows.length > 0 ? rows[0] : null
}

/** Run an INSERT/UPDATE/DELETE and return the number of affected rows */
export function execute(sql: string, params: any[] = []): number {
  const db = getDb()
  db.run(sql, params)
  lastId = queryOne('SELECT last_insert_rowid() as id')?.id ?? 0
  saveDb()
  return db.getRowsModified()
}

/** Get the last inserted row ID (call after execute) */
export function lastInsertId(): number {
  return lastId
}

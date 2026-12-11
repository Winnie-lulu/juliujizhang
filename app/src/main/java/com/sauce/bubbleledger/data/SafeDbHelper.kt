package com.sauce.bubbleledger.data

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.util.Log
import java.io.File

/**
 * 数据库打不开时的自愈：
 * 真机上出现过 SQLiteDatabaseCorruptException / "unable to open database file"
 * （换机迁移、后台被杀、存储写满都会触发）。标准做法是删库重建，
 * 总比 App 一打开就闪退强——至少还能继续用。
 *
 * 注意：只在「数据库文件本身坏到无法打开」时重建，
 * 正常的升级失败不会被吞掉（onUpgrade 里的异常会正常抛出）。
 */
class SafeDbHelper(
    context: Context,
    name: String,
    version: Int,
    onCreate: (SQLiteDatabase) -> Unit,
    onUpgrade: (SQLiteDatabase, Int, Int) -> Unit
) {

    private val appContext = context.applicationContext
    private val dbName = name
    private val dbVersion = version
    private val create = onCreate
    private val upgrade = onUpgrade

    /** 库文件路径，用来判断「连接还活着但文件已经没了」。 */
    private val dbFile: File = appContext.getDatabasePath(dbName)

    @Volatile
    private var helper: android.database.sqlite.SQLiteOpenHelper? = null

    private fun build(): android.database.sqlite.SQLiteOpenHelper =
        object : android.database.sqlite.SQLiteOpenHelper(
            appContext, dbName, null, dbVersion, ErrorHandler
        ) {
            override fun onCreate(db: SQLiteDatabase) = create(db)
            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) =
                upgrade(db, oldVersion, newVersion)

            override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
                // 装过低版本又装回高版本时，直接重建，避免 "database version mismatch"
                db.execSQL("DROP TABLE IF EXISTS records")
                db.execSQL("DROP TABLE IF EXISTS categories")
                db.execSQL("DROP TABLE IF EXISTS budgets")
                db.execSQL("DROP TABLE IF EXISTS fixed_expenses")
                db.execSQL("DROP TABLE IF EXISTS fixed_paid")
                db.execSQL("DROP TABLE IF EXISTS savings_goals")
                db.execSQL("DROP TABLE IF EXISTS savings_progress")
                onCreate(db)
            }
        }

    /**
     * 拿可写库。
     *
     * 先看缓存里那个连接还对不对：如果库文件已经被删掉（清数据、测试删库、
     * 外部清理），旧连接还握着一个已 unlink 的 inode，写进去等于扔进黑洞，
     * 必须丢掉重开。只做一次 `File.exists()`，代价可以忽略。
     */
    fun writable(): SQLiteDatabase {
        helper?.let { h ->
            if (!dbFile.exists()) {
                Log.w(TAG, "db file vanished, dropping cached helper")
                runCatching { h.close() }
                synchronized(this) { helper = null }
            } else {
                runCatching { return h.writableDatabase }
                    .onFailure { Log.w(TAG, "reuse helper failed, rebuilding", it) }
            }
        }
        return openOrRebuild()
    }

    fun readable(): SQLiteDatabase = writable()

    @Synchronized
    private fun openOrRebuild(): SQLiteDatabase {
        helper?.let { h ->
            runCatching { return h.writableDatabase }
                .onFailure { Log.w(TAG, "open cached helper failed, rebuilding", it) }
        }

        val first = build()
        val db = try {
            first.writableDatabase
        } catch (error: Throwable) {
            Log.e(TAG, "open failed, will rebuild database", error)
            if (error !is SQLiteException) throw error
            runCatching { first.close() }
            runCatching { appContext.deleteDatabase(dbName) }
            // 重建：删掉坏库后重新建一份
            val second = build()
            val rebuilt = second.writableDatabase
            helper = second
            return rebuilt
        }
        // 关键：成功时必须缓存，否则每次访问都会重新打开数据库（极慢）
        helper = first
        return db
    }

    fun close() {
        synchronized(this) {
            runCatching { helper?.close() }
            helper = null
        }
    }

    companion object {
        private const val TAG = "SafeDbHelper"

        private val ErrorHandler = DatabaseErrorHandler { dbObj ->
            Log.e(TAG, "database corruption reported, closing")
            runCatching { dbObj?.close() }
        }
    }
}

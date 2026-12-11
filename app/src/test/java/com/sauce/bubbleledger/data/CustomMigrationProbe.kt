package com.sauce.bubbleledger.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase

/**
 * 测试专用：把库升到当前版本，触发一次 [Schema.ensure]。
 *
 * 生产代码里 migration 由 `SQLiteOpenHelper.onUpgrade` 驱动，
 * 测试里不方便直接拿到那个回调，所以开一个小口子。
 */
object CustomMigrationProbe {

    fun migrateToCurrent(context: Context) {
        DbHelper.resetForTests()
        val shared = DbHelper.shared(context.applicationContext)
        shared.writable() // 触发 onCreate / onUpgrade
        val db = shared.writable()
        if (db.version < Schema.DB_VERSION) {
            db.beginTransaction()
            try {
                Schema.ensure(db)
                db.version = Schema.DB_VERSION
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        // 无论如何都跑一次幂等校验
        Schema.ensure(db)
        if (db.version != Schema.DB_VERSION) db.version = Schema.DB_VERSION
    }
}

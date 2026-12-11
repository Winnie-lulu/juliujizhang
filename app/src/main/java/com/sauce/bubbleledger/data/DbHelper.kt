package com.sauce.bubbleledger.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase

/**
 * 数据库入口：全进程复用**同一个** [SafeDbHelper]。
 *
 * ### 为什么要改成单例
 *
 * 之前每个 `LedgerRepository(context)` 都 new 一个 `DbHelper`，也就 new 一个
 * `SQLiteOpenHelper`。而 `SQLiteOpenHelper` 第一次拿可写库时会跑
 * `onCreate` / `onUpgrade`（这里是 [Schema.ensure]，要写锁）。
 *
 * 小组件的刷新走自己的后台线程（`refreshAll` → `WidgetData.load` → 新建
 * `LedgerRepository`），用户点保存走 `viewModelScope` 的 IO 线程。两条链路各开
 * 一个 helper，就变成**两个连接同时抢同一个库的写锁**。
 * 真机（尤其国产 ROM）上写锁竞争超时，`insertOrThrow` 抛
 * `SQLiteDatabaseLockedException`；那个异常没人 catch，从 `viewModelScope` 的
 * 协程冒到主线程 —— 表现就是「点保存，App 闪退」。
 *
 * 现在：
 *  1. helper 只有一份，不再反复跑 schema 校验；
 *  2. 用 applicationContext，不会泄漏 Activity；
 *  3. 单个 SQLiteOpenHelper 内部本身就带连接锁，多线程访问是安全的。
 */
class DbHelper(context: Context) {

    private val safe: SafeDbHelper = shared(context)

    val readable: SQLiteDatabase get() = safe.readable()
    val writable: SQLiteDatabase get() = safe.writable()

    companion object {

        @Volatile
        private var instance: SafeDbHelper? = null

        /** [instance] 属于哪个 applicationContext。 */
        @Volatile
        private var instanceOwner: Context? = null

        /** 本进程是否已经做过一次全量结构校验。 */
        private val schemaEnsured = java.util.concurrent.atomic.AtomicBoolean(false)

        /**
         * 启动时跑一次全量结构校验。
         *
         * 为什么不能只靠 `onUpgrade`：
         * 升级回调只在 `user_version` 变小时触发。用户的库可能是更早的原型版本建的
         * （比如 categories 表连 icon 列都没有），而版本号早已被抬高，
         * 于是 onUpgrade 永远不会再跑，查询就会一直报
         * `no such column: c.icon`，整个账本打不开。
         *
         * 这里每次进程启动都补一遍缺列，代价只是几十次 PRAGMA。
         */
        fun ensureSchema(context: Context) {
            if (schemaEnsured.get()) return
            synchronized(this) {
                if (schemaEnsured.get()) return
                val db = shared(context.applicationContext).writable()
                Schema.ensure(db)
                schemaEnsured.set(true)
            }
        }

        /** 供测试重置（删库后必须清掉缓存，否则还连着旧文件）。 */
        internal fun resetForTests() {
            synchronized(this) {
                runCatching { instance?.close() }
                instance = null
                instanceOwner = null
                schemaEnsured.set(false)
            }
        }

        /**
         * 拿全进程唯一的 helper。
         *
         * 会校验**这份连接是不是当前 Context 的**：Robolectric 每个测试方法
         * 都换一个新的 Application 和一套新的临时目录，而 static 变量跨方法
         * 存活，不校验的话第二个测试会连着上一个测试已经删掉的库，
         * 读出来永远是空账本。真机上只有一个 Application，这个分支不触发。
         */
        fun shared(context: Context): SafeDbHelper {
            val app = context.applicationContext
            instance?.let { if (instanceOwner === app) return it }

            return synchronized(this) {
                val cached = instance
                if (cached != null && instanceOwner === app) {
                    cached
                } else {
                    runCatching { cached?.close() }
                    SafeDbHelper(
                        context = app,
                        name = Schema.DB_NAME,
                        version = Schema.DB_VERSION,
                        onCreate = { db -> Schema.createAll(db) },
                        onUpgrade = { db, _, _ -> Schema.ensure(db) }
                    ).also {
                        instance = it
                        instanceOwner = app
                    }
                }
            }
        }
    }
}

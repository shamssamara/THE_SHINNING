package com.theshinning.market.data.cloud

import android.content.Context
import androidx.room.*
import org.json.JSONArray
import org.json.JSONObject

/** Real Room cache: one row per model, scoped to the signed-in account. */
@Entity(tableName = "cached_records", primaryKeys = ["scope", "kind", "remoteId"])
data class CachedRecord(val scope: String, val kind: String, val remoteId: String, val json: String)

@Dao
interface CachedRecordDao {
    @Query("SELECT * FROM cached_records WHERE scope = :scope")
    suspend fun read(scope: String): List<CachedRecord>

    @Query("DELETE FROM cached_records WHERE scope = :scope")
    suspend fun clear(scope: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<CachedRecord>)

    @Transaction
    suspend fun replace(scope: String, rows: List<CachedRecord>) {
        clear(scope)
        if (rows.isNotEmpty()) insertAll(rows)
    }
}

@Database(entities = [CachedRecord::class], version = 1, exportSchema = false)
abstract class CacheDatabase : RoomDatabase() {
    abstract fun records(): CachedRecordDao
}

class RoomMarketCache(context: Context) {
    private val dao = Room.databaseBuilder(context.applicationContext, CacheDatabase::class.java, "the_shinning_cloud_cache.db").build().records()
    private val sections = listOf("users", "products", "reviews", "cart", "orders", "addresses")
    suspend fun read(scope: String): JSONObject {
        val rows = dao.read(scope)
        val root = JSONObject()
        sections.forEach { kind ->
            root.put(kind, JSONArray().apply { rows.filter { it.kind == kind }.forEach { put(JSONObject(it.json)) } })
        }
        return root
    }
    suspend fun write(scope: String, root: JSONObject) {
        val rows = buildList {
            sections.forEach { kind ->
                val items = root.optJSONArray(kind) ?: JSONArray()
                for (index in 0 until items.length()) {
                    val item = items.getJSONObject(index)
                    val id = when (kind) {
                        "cart" -> "${item.optString("user")}:${item.optString("product")}"
                        else -> item.getString("id")
                    }
                    add(CachedRecord(scope, kind, id, item.toString()))
                }
            }
        }
        dao.replace(scope, rows)
    }
}

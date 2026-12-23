package ir.ac.kut.farnama.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ir.ac.kut.farnama.domain.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "requests")
internal data class RequestRow(
    @PrimaryKey val id: String,
    val title: String,
    val organizer: String,
    val description: String,
    val startDate: String,
    val startTime: String,
    val endDate: String,
    val endTime: String,
    val venue: String,
    val cost: String,
    val updatedAt: Long,
    val poster: String? = null
)

@Entity(
    tableName = "request_people",
    primaryKeys = ["requestId", "position"],
    foreignKeys = [ForeignKey(entity = RequestRow::class, parentColumns = ["id"],
        childColumns = ["requestId"], onDelete = ForeignKey.CASCADE)]
)
internal data class PersonRow(val requestId: String, val position: Int, @Embedded val person: EventPerson)

@Entity(
    tableName = "request_facilities",
    primaryKeys = ["requestId", "name"],
    foreignKeys = [ForeignKey(entity = RequestRow::class, parentColumns = ["id"],
        childColumns = ["requestId"], onDelete = ForeignKey.CASCADE)]
)
internal data class FacilityRow(val requestId: String, val name: String, val value: String?)

@Entity(
    tableName = "request_confirmations",
    foreignKeys = [ForeignKey(entity = RequestRow::class, parentColumns = ["id"],
        childColumns = ["requestId"], onDelete = ForeignKey.RESTRICT)]
)
internal data class ConfirmationRow(@PrimaryKey val requestId: String, @Embedded val confirmation: RequestConfirmation)

@Entity(
    tableName = "request_reviews",
    primaryKeys = ["requestId", "stage"],
    foreignKeys = [ForeignKey(entity = ConfirmationRow::class, parentColumns = ["requestId"],
        childColumns = ["requestId"], onDelete = ForeignKey.CASCADE)]
)
internal data class ReviewRow(val requestId: String, @Embedded val decision: ReviewDecision)

internal data class RequestWithDetails(
    @Embedded val request: RequestRow,
    @Relation(parentColumn = "id", entityColumn = "requestId") val people: List<PersonRow>,
    @Relation(parentColumn = "id", entityColumn = "requestId") val facilities: List<FacilityRow>,
    @Relation(parentColumn = "id", entityColumn = "requestId") val confirmation: ConfirmationRow?,
    @Relation(parentColumn = "id", entityColumn = "requestId") val reviews: List<ReviewRow>
) {
    fun toRequest() = with(request) {
        EventRequest(id, title, organizer, description, startDate, startTime, endDate, endTime,
            venue, cost, people.sortedBy { it.position }.map { it.person },
            EventNeeds(
                facilities.filter { it.value == null }.map { it.name }.toSet(),
                facilities.mapNotNull { item -> item.value?.let { item.name to it } }.toMap()
            ), confirmation?.confirmation, reviews.map { it.decision }.sortedBy { it.stage }, poster)
    }
}

@Dao
internal interface RequestDao {
    @Query("SELECT COUNT(*) FROM requests r WHERE NOT EXISTS (SELECT 1 FROM request_confirmations c WHERE c.requestId = r.id)")
    fun pendingCount(): Flow<Int>

    @Transaction
    @Query("""SELECT r.* FROM requests r LEFT JOIN request_confirmations c ON r.id = c.requestId
        ORDER BY c.requestId IS NOT NULL, r.updatedAt DESC""")
    fun observe(): Flow<List<RequestWithDetails>>

    @Insert suspend fun insert(request: RequestRow)
    @Update suspend fun update(request: RequestRow): Int
    @Insert suspend fun insertPeople(people: List<PersonRow>)
    @Insert suspend fun insertFacilities(facilities: List<FacilityRow>)
    @Insert suspend fun confirm(row: ConfirmationRow)

    @Insert suspend fun insertReview(row: ReviewRow)

    @Query("SELECT * FROM request_reviews WHERE requestId = :id ORDER BY stage")
    suspend fun reviews(id: String): List<ReviewRow>

    @Query("SELECT poster FROM requests WHERE id = :id")
    suspend fun poster(id: String): String?

    @Query("SELECT title FROM requests WHERE id = :id")
    suspend fun title(id: String): String

    @Query("SELECT EXISTS(SELECT 1 FROM request_confirmations WHERE requestId = :id)")
    suspend fun confirmed(id: String): Boolean

    @Query("DELETE FROM request_people WHERE requestId = :id")
    suspend fun clearPeople(id: String)

    @Query("DELETE FROM request_facilities WHERE requestId = :id")
    suspend fun clearFacilities(id: String)

    @Query("DELETE FROM requests WHERE id = :id AND NOT EXISTS (SELECT 1 FROM request_confirmations WHERE requestId = :id)")
    suspend fun delete(id: String): Int
}

@Database(
    entities = [RequestRow::class, PersonRow::class, FacilityRow::class, ConfirmationRow::class, ReviewRow::class, MessageRow::class],
    version = 4,
    exportSchema = false
)
internal abstract class RequestDatabase : RoomDatabase() {
    abstract fun messages(): MessageDao
    abstract fun requests(): RequestDao

    companion object {
        val migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE request_reviews (
                    requestId TEXT NOT NULL, stage INTEGER NOT NULL, approved INTEGER NOT NULL,
                    note TEXT NOT NULL, PRIMARY KEY(requestId, stage),
                    FOREIGN KEY(requestId) REFERENCES request_confirmations(requestId) ON DELETE CASCADE
                )""")
            }
        }

        val migration2To3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE messages (
                    id TEXT NOT NULL PRIMARY KEY, contact TEXT NOT NULL, subject TEXT NOT NULL,
                    body TEXT NOT NULL, timestamp INTEGER NOT NULL, state TEXT NOT NULL,
                    unread INTEGER NOT NULL, systemNotice INTEGER NOT NULL
                )""")
            }
        }

        val migration3To4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE requests ADD COLUMN poster TEXT")
            }
        }

        @Volatile private var instance: RequestDatabase? = null

        fun get(context: Context): RequestDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, RequestDatabase::class.java,
                "farnama-requests.db").addMigrations(migration1To2, migration2To3, migration3To4).build().also { instance = it }
        }
    }
}

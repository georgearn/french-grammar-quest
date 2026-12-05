package com.example.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    SavedGenerationEntity::class,
    RuleVisitEntity::class,
    MapNodePositionEntity::class
  ],
  version = 6,
  exportSchema = false
)
internal abstract class GrammarDatabase : RoomDatabase() {
  abstract fun grammarDao(): GrammarDao

  companion object {
    @Volatile
    private var INSTANCE: GrammarDatabase? = null

    /**
     * v4 drops the tables of the removed quest-map/quiz/speed-drill flow. An explicit migration
     * (rather than the destructive fallback) keeps the user's training progress and saved generations.
     */
    private val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS user_stats")
        db.execSQL("DROP TABLE IF EXISTS lesson_progress")
        db.execSQL("DROP TABLE IF EXISTS mistakes")
        db.execSQL("DROP TABLE IF EXISTS achievements")
      }
    }

    /** v5 adds the grammar map: visited rules and saved node positions. */
    private val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS `rule_visit` (`ruleId` TEXT NOT NULL, `firstSeen` INTEGER NOT NULL, " +
            "`lastSeen` INTEGER NOT NULL, PRIMARY KEY(`ruleId`))"
        )
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS `map_node_position` (`ruleId` TEXT NOT NULL, `x` REAL NOT NULL, " +
            "`y` REAL NOT NULL, PRIMARY KEY(`ruleId`))"
        )
      }
    }

    /**
     * v6 removes the Training path. Rules practised there stay on the grammar map (they count as
     * explored), then the progress table goes.
     */
    private val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "INSERT OR IGNORE INTO `rule_visit` (`ruleId`, `firstSeen`, `lastSeen`) " +
            "SELECT `ruleId`, `lastTrainedTimestamp`, `lastTrainedTimestamp` FROM `rule_training_progress` " +
            "WHERE `sessionsCompleted` > 0"
        )
        db.execSQL("DROP TABLE IF EXISTS `rule_training_progress`")
      }
    }

    fun getDatabase(context: Context): GrammarDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          GrammarDatabase::class.java,
          "french_grammar_quest.db"
        )
          .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}

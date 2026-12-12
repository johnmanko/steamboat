package com.johnmanko.app.steamboat.data.db

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        ContactEntity::class,
        ConversationEntity::class,
        ConversationMemberEntity::class,
        MessageEntity::class,
        DeletedMessageEntity::class,
        LinkPreviewEntity::class,
        MessageReactionEntity::class,
    ],
    version = 17,
    exportSchema = true,
)
abstract class SteamboatDatabase : RoomDatabase() {
    abstract fun contacts(): ContactDao

    abstract fun conversations(): ConversationDao

    abstract fun members(): ConversationMemberDao

    abstract fun messages(): MessageDao

    abstract fun deletedMessages(): DeletedMessageDao

    abstract fun linkPreviews(): LinkPreviewDao

    abstract fun reactions(): MessageReactionDao

    companion object {
        fun create(context: Context): SteamboatDatabase {
            val file = context.applicationContext.getDatabasePath("steamboat.db")
            file.parentFile?.mkdirs()
            return Room.databaseBuilder<SteamboatDatabase>(
                context = context.applicationContext,
                name = file.absolutePath,
            )
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                    MIGRATION_12_13,
                    MIGRATION_13_14,
                    MIGRATION_14_15,
                    MIGRATION_15_16,
                    MIGRATION_16_17,
                )
                .build()
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "ALTER TABLE conversations ADD COLUMN groupName TEXT NOT NULL DEFAULT ''",
                ).use { it.step() }
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "ALTER TABLE messages ADD COLUMN sendAt INTEGER NOT NULL DEFAULT 0",
                ).use { it.step() }
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "CREATE INDEX IF NOT EXISTS `index_messages_reactionOf` ON `messages` (`reactionOf`)",
                ).use { it.step() }
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare("ALTER TABLE messages ADD COLUMN reactionOf INTEGER").use { it.step() }
                connection.prepare(
                    """
                    CREATE TABLE IF NOT EXISTS `message_reactions` (
                        `messageId` INTEGER NOT NULL,
                        `senderKey` TEXT NOT NULL,
                        `emoji` TEXT NOT NULL,
                        `sourceProviderKey` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`messageId`, `senderKey`),
                        FOREIGN KEY(`messageId`) REFERENCES `messages`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                ).use { it.step() }
                connection.prepare(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_message_reactions_sourceProviderKey` ON `message_reactions` (`sourceProviderKey`)",
                ).use { it.step() }
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare("ALTER TABLE messages ADD COLUMN mediaPath TEXT").use { it.step() }
                connection.prepare("ALTER TABLE messages ADD COLUMN mediaMime TEXT").use { it.step() }
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    """
                    CREATE TABLE IF NOT EXISTS `conversation_members` (
                        `conversationId` INTEGER NOT NULL,
                        `matchKey` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        PRIMARY KEY(`conversationId`, `matchKey`),
                        FOREIGN KEY(`conversationId`) REFERENCES `conversations`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                ).use { it.step() }
                connection.prepare(
                    "CREATE INDEX IF NOT EXISTS `index_conversation_members_matchKey` ON `conversation_members` (`matchKey`)",
                ).use { it.step() }
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare("ALTER TABLE messages ADD COLUMN senderMatchKey TEXT").use { it.step() }
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare("ALTER TABLE messages ADD COLUMN attachments TEXT").use { it.step() }
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    """
                    CREATE TABLE IF NOT EXISTS `deleted_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `providerKey` TEXT NOT NULL
                    )
                    """.trimIndent(),
                ).use { it.step() }
                connection.prepare(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_deleted_messages_providerKey` ON `deleted_messages` (`providerKey`)",
                ).use { it.step() }
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "ALTER TABLE link_previews ADD COLUMN fetchedAt INTEGER NOT NULL DEFAULT 0",
                ).use { it.step() }
                connection.prepare(
                    "UPDATE link_previews SET fetchedAt = (strftime('%s','now') * 1000) WHERE fetchedAt = 0",
                ).use { it.step() }
                connection.prepare(
                    "CREATE INDEX IF NOT EXISTS `index_link_previews_fetchedAt` ON `link_previews` (`fetchedAt`)",
                ).use { it.step() }
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    """
                    CREATE TABLE IF NOT EXISTS `link_previews` (
                        `messageId` INTEGER NOT NULL,
                        `url` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `imageUrl` TEXT NOT NULL,
                        PRIMARY KEY(`messageId`, `url`),
                        FOREIGN KEY(`messageId`) REFERENCES `messages`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                ).use { it.step() }
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "ALTER TABLE messages ADD COLUMN pinNote TEXT NOT NULL DEFAULT ''",
                ).use { it.step() }
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "ALTER TABLE messages ADD COLUMN pinnedAt INTEGER NOT NULL DEFAULT 0",
                ).use { it.step() }
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "ALTER TABLE conversations ADD COLUMN pinnedAt INTEGER NOT NULL DEFAULT 0",
                ).use { it.step() }
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "ALTER TABLE conversations ADD COLUMN draftBody TEXT NOT NULL DEFAULT ''",
                ).use { it.step() }
                connection.prepare(
                    "ALTER TABLE conversations ADD COLUMN draftAttachments TEXT NOT NULL DEFAULT ''",
                ).use { it.step() }
                connection.prepare(
                    "ALTER TABLE conversations ADD COLUMN draftAt INTEGER NOT NULL DEFAULT 0",
                ).use { it.step() }
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.prepare(
                    "ALTER TABLE contacts ADD COLUMN phoneType INTEGER NOT NULL DEFAULT -1",
                ).use { it.step() }
                connection.prepare(
                    "ALTER TABLE contacts ADD COLUMN phoneLabel TEXT NOT NULL DEFAULT ''",
                ).use { it.step() }
            }
        }
    }
}

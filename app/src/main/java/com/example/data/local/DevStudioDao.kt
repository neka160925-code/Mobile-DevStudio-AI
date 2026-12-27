package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DevStudioDao {

    // --- Projects ---
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    fun observeProject(projectId: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("UPDATE projects SET updatedAt = :timestamp WHERE id = :projectId")
    suspend fun touchProject(projectId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE projects SET aiMemoryNotes = :notes, updatedAt = :timestamp WHERE id = :projectId")
    suspend fun updateProjectNotes(
        projectId: Long,
        notes: String,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)

    // --- Files ---
    @Query("SELECT * FROM project_files WHERE projectId = :projectId ORDER BY path ASC")
    fun observeFiles(projectId: Long): Flow<List<ProjectFileEntity>>

    @Query("SELECT * FROM project_files WHERE projectId = :projectId ORDER BY path ASC")
    suspend fun getFilesSync(projectId: Long): List<ProjectFileEntity>

    @Query("SELECT COUNT(*) FROM project_files WHERE projectId = :projectId")
    suspend fun getFileCount(projectId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFile(file: ProjectFileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFiles(files: List<ProjectFileEntity>)

    @Query("DELETE FROM project_files WHERE projectId = :projectId AND path = :path")
    suspend fun deleteFile(projectId: Long, path: String)

    @Query("DELETE FROM project_files WHERE projectId = :projectId")
    suspend fun deleteAllFilesForProject(projectId: Long)

    // --- Chat ---
    @Query("SELECT * FROM chat_messages WHERE projectId = :projectId ORDER BY createdAt ASC, id ASC")
    fun observeChatMessages(projectId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE projectId = :projectId ORDER BY createdAt DESC, id DESC LIMIT :limit")
    suspend fun getRecentChatMessages(projectId: Long, limit: Int = 10): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    // --- Snapshots (Version History / Undo) ---
    @Query("SELECT * FROM project_snapshots WHERE projectId = :projectId ORDER BY createdAt DESC, id DESC")
    fun observeSnapshots(projectId: Long): Flow<List<ProjectSnapshotEntity>>

    @Query("SELECT * FROM project_snapshots WHERE projectId = :projectId ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun getLatestSnapshot(projectId: Long): ProjectSnapshotEntity?

    @Query("SELECT * FROM project_snapshots WHERE id = :snapshotId")
    suspend fun getSnapshotById(snapshotId: Long): ProjectSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: ProjectSnapshotEntity): Long

    @Query("DELETE FROM project_snapshots WHERE id = :snapshotId")
    suspend fun deleteSnapshotById(snapshotId: Long)

    @Transaction
    suspend fun replaceAllProjectFiles(projectId: Long, files: List<ProjectFileEntity>) {
        deleteAllFilesForProject(projectId)
        upsertFiles(files)
        touchProject(projectId)
    }

    @Transaction
    suspend fun createProjectWithInitialFiles(
        project: ProjectEntity,
        files: List<Pair<String, String>>,
        welcomeMessage: String
    ): Long {
        val projectId = insertProject(project)
        val now = System.currentTimeMillis()
        val entities = files.map { (path, content) ->
            ProjectFileEntity(
                projectId = projectId,
                path = path.trimStart('/'),
                content = content,
                updatedAt = now
            )
        }
        upsertFiles(entities)
        insertChatMessage(
            ChatMessageEntity(
                projectId = projectId,
                role = "assistant",
                content = welcomeMessage,
                changedFilesCount = entities.size,
                createdAt = now
            )
        )
        return projectId
    }
}

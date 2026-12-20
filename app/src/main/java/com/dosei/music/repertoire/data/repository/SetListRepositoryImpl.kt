package com.dosei.music.repertoire.data.repository

import com.dosei.music.repertoire.data.remote.SetListRemoteDataSource
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.repository.SetListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SetListRepositoryImpl @Inject constructor(
    private val remote: SetListRemoteDataSource,
) : SetListRepository {

    override fun getSetLists(): Flow<List<SetList>> =
        remote.setLists().map { setLists -> setLists.sortedByDescending { it.createdAt } }

    override fun getSetList(id: String): Flow<SetList?> =
        remote.setLists().map { setLists -> setLists.find { it.id == id } }.distinctUntilChanged()

    override suspend fun saveSetList(setList: SetList) = remote.save(setList)

    override suspend fun deleteSetList(id: String) = remote.delete(id)
}

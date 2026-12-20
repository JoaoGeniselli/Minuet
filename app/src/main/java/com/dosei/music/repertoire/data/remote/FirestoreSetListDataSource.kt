package com.dosei.music.repertoire.data.remote

import com.dosei.music.repertoire.di.ApplicationScope
import com.dosei.music.repertoire.domain.model.SetList
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreSetListDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    @ApplicationScope scope: CoroutineScope,
) : SetListRemoteDataSource {

    private val setLists = auth.sharedPerUser(scope) { userId ->
        firestore.memberDocuments(Collections.SET_LISTS, userId)
            .documents { setListFromFields(it.id, it.data.orEmpty()) }
    }

    override fun setLists(): Flow<List<SetList>> = setLists

    override fun save(setList: SetList) {
        val (data, options) = ownedDocumentWrite(auth.requireUserId(), setList.toFields())
        document(setList.id).set(data, options).logFailure()
    }

    override fun delete(setListId: String) {
        document(setListId).delete().logFailure()
    }

    private fun document(setListId: String) = firestore.collection(Collections.SET_LISTS).document(setListId)
}

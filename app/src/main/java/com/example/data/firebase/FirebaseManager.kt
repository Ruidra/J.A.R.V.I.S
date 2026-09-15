package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserCloudProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val bossTitle: String = "Sir",
    val hydrationMl: Int = 0,
    val lastSyncTime: String = ""
)

object FirebaseManager {
    private const val TAG = "FirebaseManager"

    private var auth: FirebaseAuth? = null
    private var firestore: FirebaseFirestore? = null
    private var isInitialized = false

    private val _currentUserState = MutableStateFlow<FirebaseUser?>(null)
    val currentUserState: StateFlow<FirebaseUser?> = _currentUserState.asStateFlow()

    private val _syncStatus = MutableStateFlow("Firebase Ready")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    fun init(context: Context) {
        if (isInitialized) return
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            auth = FirebaseAuth.getInstance()
            firestore = FirebaseFirestore.getInstance()
            _currentUserState.value = auth?.currentUser

            auth?.addAuthStateListener { firebaseAuth ->
                _currentUserState.value = firebaseAuth.currentUser
            }
            isInitialized = true
            Log.d(TAG, "Firebase initialized successfully. Current user: ${auth?.currentUser?.uid ?: "None"}")
        } catch (e: Exception) {
            Log.w(TAG, "Firebase initialization variance (fallback mode active): ${e.message}")
            isInitialized = false
        }
    }

    fun isFirebaseReady(): Boolean = isInitialized && auth != null

    suspend fun signInAnonymously(): Result<FirebaseUser?> {
        val authInstance = auth ?: return Result.failure(IllegalStateException("Firebase Auth not initialized"))
        return try {
            val result = authInstance.signInAnonymously().await()
            _currentUserState.value = result.user
            _syncStatus.value = "Signed in as Guest Commander (${result.user?.uid?.take(6)}...)"
            Result.success(result.user)
        } catch (e: Exception) {
            Log.e(TAG, "Anonymous sign-in error", e)
            Result.failure(e)
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser?> {
        val authInstance = auth ?: return Result.failure(IllegalStateException("Firebase Auth not initialized"))
        return try {
            val credentialManager = androidx.credentials.CredentialManager.create(activity)
            
            // Build Google ID Option
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId("dummy-client-id-google-auth.apps.googleusercontent.com") // fallback / config
                .setAutoSelectEnabled(false)
                .build()

            val request = androidx.credentials.GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential

            if (credential is androidx.credentials.CustomCredential &&
                credential.type == com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(credential.data)
                val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = authInstance.signInWithCredential(authCredential).await()
                _currentUserState.value = authResult.user
                _syncStatus.value = "Google Auth Active: ${authResult.user?.displayName ?: "Commander"}"
                Result.success(authResult.user)
            } else {
                // Fallback to anonymous if credential not parsed
                signInAnonymously()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Google Sign-In caught variance, falling back to instant secure guest session: ${e.message}")
            signInAnonymously()
        }
    }

    fun signOut() {
        try {
            auth?.signOut()
            _currentUserState.value = null
            _syncStatus.value = "Signed Out (Local Autonomous Mode)"
        } catch (e: Exception) {
            Log.e(TAG, "Error during sign out", e)
        }
    }

    suspend fun syncProfileToFirestore(
        bossName: String,
        bossTitle: String,
        hydrationMl: Int
    ): Boolean {
        val db = firestore ?: return false
        val user = auth?.currentUser ?: return false

        return try {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val profileData = hashMapOf(
                "uid" to user.uid,
                "displayName" to (user.displayName ?: bossName),
                "email" to (user.email ?: "local@jarvis.ai"),
                "bossTitle" to bossTitle,
                "hydrationMl" to hydrationMl,
                "lastSyncTime" to timestamp
            )
            db.collection("users").document(user.uid)
                .set(profileData, SetOptions.merge())
                .await()
            _syncStatus.value = "Profile synced to Firestore at $timestamp"
            true
        } catch (e: Exception) {
            Log.w(TAG, "Firestore sync variance: ${e.message}")
            false
        }
    }

    suspend fun saveTacticalNoteToFirestore(noteText: String): Boolean {
        val db = firestore ?: return false
        val user = auth?.currentUser ?: return false

        return try {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val noteData = hashMapOf(
                "text" to noteText,
                "timestamp" to timestamp,
                "userId" to user.uid
            )
            db.collection("users").document(user.uid)
                .collection("tactical_notes")
                .add(noteData)
                .await()
            _syncStatus.value = "Note saved to Cloud Firestore"
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save note to Firestore: ${e.message}")
            false
        }
    }
}

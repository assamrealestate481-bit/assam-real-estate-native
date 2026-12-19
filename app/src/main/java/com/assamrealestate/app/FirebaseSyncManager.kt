package com.assamrealestate.app

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

data class CustomTabItem(
    val id: String = "",
    val title: String = "",
    val pageHeading: String = "",
    val pageContent: String = ""
)

object FirebaseSyncManager {
    private const val ROOT_PATH = "assamrealestate_v1"
    private const val PROPERTIES_KEY = "realestate_app_properties_v2"
    private const val BRANDING_KEY = "realestate_app_branding_v1"
    private const val CUSTOM_TABS_KEY = "realestate_app_custom_tabs_v1"

    private val db by lazy {
        FirebaseDatabase.getInstance(
            "https://assamrealestate-a524d-default-rtdb.asia-southeast1.firebasedatabase.app"
        )
    }

    fun observeProperties(onUpdate: (List>) -> Unit) {
        db.reference.child("$ROOT_PATH/$PROPERTIES_KEY/data")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf>()
                    for (child in snapshot.children) {
                        val map = child.value as? Map<*, *> ?: continue
                        @Suppress("UNCHECKED_CAST")
                        list.add(map as Map<String, Any>)
                    }
                    onUpdate(list)
                }

                override fun onCancelled(error: DatabaseError) = Unit
            })
    }

    fun observeAppTitle(onTitle: (String) -> Unit) {
        db.reference.child("$ROOT_PATH/$BRANDING_KEY/data/appName")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val name = snapshot.getValue(String::class.java)
                    if (!name.isNullOrBlank()) onTitle(name)
                }

                override fun onCancelled(error: DatabaseError) = Unit
            })
    }

    fun observeCustomTabs(onUpdate: (List<CustomTabItem>) -> Unit) {
        db.reference.child("$ROOT_PATH/$CUSTOM_TABS_KEY/data")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val tabs = mutableListOf<CustomTabItem>()
                    for (child in snapshot.children) {
                        val id = child.child("id").getValue(String::class.java) ?: child.key ?: ""
                        val title = child.child("title").getValue(String::class.java) ?: continue
                        val heading = child.child("pageHeading").getValue(String::class.java) ?: title
                        val content = child.child("pageContent").getValue(String::class.java) ?: ""
                        tabs.add(CustomTabItem(id, title, heading, content))
                    }
                    onUpdate(tabs)
                }

                override fun onCancelled(error: DatabaseError) = Unit
            })
    }
}

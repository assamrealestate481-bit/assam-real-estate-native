package com.assamrealestate.app

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

data class PropertyItem(
    val id: String = "",
    val title: String = "",
    val location: String = "",
    val price: String = "",
    val type: String = ""
)

data class CustomTabItem(
    val id: String = "",
    val title: String = "",
    val route: String = ""
)

object FirebaseSyncManager {

    private const val DB_URL =
        "https://assamrealestate-a524d-default-rtdb.asia-southeast1.firebasedatabase.app"

    private val db by lazy {
        FirebaseDatabase.getInstance(DB_URL)
    }

    fun observeProperties(
        onUpdate: (List<PropertyItem>) -> Unit,
        onError: (String) -> Unit
    ) {
        db.getReference("assamrealestate_v1/realestate_app_properties_v2")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<PropertyItem>()
                    for (child in snapshot.children) {
                        val id = child.key.orEmpty()
                        val title = child.child("title").getValue(String::class.java)
                            ?: child.child("name").getValue(String::class.java)
                            ?: "Property"
                        val location = child.child("location").getValue(String::class.java)
                            ?: child.child("district").getValue(String::class.java)
                            ?: "Assam"
                        val price = child.child("price").getValue(String::class.java)
                            ?: child.child("priceText").getValue(String::class.java)
                            ?: ""
                        val type = child.child("type").getValue(String::class.java)
                            ?: child.child("category").getValue(String::class.java)
                            ?: ""
                        list.add(PropertyItem(id, title, location, price, type))
                    }
                    onUpdate(list)
                }

                override fun onCancelled(error: DatabaseError) {
                    onError(error.message)
                }
            })
    }

    fun observeBranding(
        onUpdate: (appName: String, primaryColor: String?) -> Unit,
        onError: (String) -> Unit
    ) {
        db.getReference("assamrealestate_v1/realestate_app_branding_v1")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val appName = snapshot.child("appName").getValue(String::class.java)
                        ?: snapshot.child("brandName").getValue(String::class.java)
                        ?: "Assam Real Estate"
                    val primaryColor = snapshot.child("primaryColor").getValue(String::class.java)
                    onUpdate(appName, primaryColor)
                }

                override fun onCancelled(error: DatabaseError) {
                    onError(error.message)
                }
            })
    }

    fun observeCustomTabs(
        onUpdate: (List<CustomTabItem>) -> Unit,
        onError: (String) -> Unit
    ) {
        db.getReference("assamrealestate_v1/realestate_app_custom_tabs_v1")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val tabs = mutableListOf<CustomTabItem>()
                    for (child in snapshot.children) {
                        val id = child.key.orEmpty()
                        val title = child.child("title").getValue(String::class.java)
                            ?: child.child("label").getValue(String::class.java)
                            ?: continue
                        val route = child.child("route").getValue(String::class.java)
                            ?: child.child("url").getValue(String::class.java)
                            ?: ""
                        tabs.add(CustomTabItem(id, title, route))
                    }
                    onUpdate(tabs)
                }

                override fun onCancelled(error: DatabaseError) {
                    onError(error.message)
                }
            })
    }
}

package com.assamrealestate.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var rvProperties: RecyclerView
    private lateinit var bottomNav: BottomNavigationView

    private val items = mutableListOf>()
    private val customTabsMap = mutableMapOf<Int, CustomTabItem>()
    private var appTitleText = "Assam Real Estate"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        toolbar = findViewById(R.id.topToolbar)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        rvProperties = findViewById(R.id.rvProperties)
        bottomNav = findViewById(R.id.bottomNav)

        setSupportActionBar(toolbar)
        rvProperties.layoutManager = LinearLayoutManager(this)
        val adapter = PropertyAdapter(items)
        rvProperties.adapter = adapter

        rebuildBottomMenu(emptyList())

        FirebaseSyncManager.observeAppTitle { title ->
            appTitleText = title
            toolbar.title = title
        }

        FirebaseSyncManager.observeProperties { list ->
            items.clear()
            items.addAll(list)
            adapter.notifyDataSetChanged()
            swipeRefresh.isRefreshing = false
        }

        FirebaseSyncManager.observeCustomTabs { tabs ->
            rebuildBottomMenu(tabs)
        }

        swipeRefresh.setOnRefreshListener {
            swipeRefresh.isRefreshing = false
        }

        bottomNav.setOnItemSelectedListener { item ->
            val customTab = customTabsMap[item.itemId]
            if (customTab != null) {
                toolbar.title = customTab.title
                MaterialAlertDialogBuilder(this)
                    .setTitle(customTab.pageHeading)
                    .setMessage(customTab.pageContent.ifBlank { "No content added yet from Admin Panel." })
                    .setPositiveButton("Close", null)
                    .show()
                return@setOnItemSelectedListener true
            }

            when (item.itemId) {
                R.id.nav_home -> toolbar.title = appTitleText
                R.id.nav_saved -> toolbar.title = "Saved Properties"
                R.id.nav_inquiries -> toolbar.title = "Inquiries"
                R.id.nav_profile -> toolbar.title = "Profile"
            }
            true
        }
    }

    private fun rebuildBottomMenu(tabs: List<CustomTabItem>) {
        val menu = bottomNav.menu
        menu.clear()
        customTabsMap.clear()

        menu.add(Menu.NONE, R.id.nav_home, 0, "Home")
            .setIcon(android.R.drawable.ic_menu_mylocation)
        menu.add(Menu.NONE, R.id.nav_saved, 1, "Saved")
            .setIcon(android.R.drawable.ic_menu_save)
        menu.add(Menu.NONE, R.id.nav_inquiries, 2, "Inquiries")
            .setIcon(android.R.drawable.ic_menu_send)
        menu.add(Menu.NONE, R.id.nav_profile, 3, "Profile")
            .setIcon(android.R.drawable.ic_menu_myplaces)

        var order = 4
        var dynamicId = 1000
        for (tab in tabs) {
            if (menu.size() >= 5) break
            val itemId = dynamicId++
            customTabsMap[itemId] = tab
            menu.add(Menu.NONE, itemId, order++, tab.title)
                .setIcon(android.R.drawable.ic_menu_info_details)
        }
    }

    private class PropertyAdapter(private val data: List>) :
        RecyclerView.Adapter<PropertyAdapter.VH>() {

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val tvTitle: TextView = view.findViewById(android.R.id.text1)
            val tvSub: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val row = data[position]
            holder.tvTitle.text = row["title"]?.toString() ?: "Property"
            val loc = row["location"]?.toString() ?: ""
            val price = row["priceLabel"]?.toString() ?: ""
            holder.tvSub.text = "$loc  •  $price"
        }

        override fun getItemCount(): Int = data.size
    }
}

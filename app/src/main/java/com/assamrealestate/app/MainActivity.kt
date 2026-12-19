package com.assamrealestate.app

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var adapter: PropertyAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        toolbar = findViewById(R.id.topAppBar)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        recyclerView = findViewById(R.id.propertyRecyclerView)
        bottomNav = findViewById(R.id.bottomNav)

        setSupportActionBar(toolbar)
        supportActionBar?.title = "Assam Real Estate"

        adapter = PropertyAdapter(emptyList()) { item ->
            Toast.makeText(
                this,
                "${item.title} - ${item.location}",
                Toast.LENGTH_SHORT
            ).show()
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        swipeRefresh.setOnRefreshListener {
            loadData()
        }

        setupDefaultBottomNav()
        loadData()
    }

    private fun setupDefaultBottomNav() {
        val menu: Menu = bottomNav.menu
        menu.clear()
        menu.add(Menu.NONE, R.id.nav_home, 0, "Home")
        menu.add(Menu.NONE, R.id.nav_saved, 1, "Saved")
        menu.add(Menu.NONE, R.id.nav_inquiries, 2, "Inquiries")
        menu.add(Menu.NONE, R.id.nav_profile, 3, "Profile")

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showMessage("Home")
                R.id.nav_saved -> showMessage("Saved Properties")
                R.id.nav_inquiries -> showMessage("Inquiries")
                R.id.nav_profile -> showMessage("Profile")
                else -> false
            }
        }
    }

    private fun showMessage(label: String): Boolean {
        Toast.makeText(this, label, Toast.LENGTH_SHORT).show()
        return true
    }

    private fun loadData() {
        swipeRefresh.isRefreshing = true

        FirebaseSyncManager.observeBranding(
            onUpdate = { appName, primaryColor ->
                supportActionBar?.title = appName
                primaryColor?.let { hex ->
                    runCatching {
                        val color = Color.parseColor(hex)
                        toolbar.setBackgroundColor(color)
                    }
                }
            },
            onError = { /* keep default branding */ }
        )

        FirebaseSyncManager.observeProperties(
            onUpdate = { items ->
                adapter.updateItems(items)
                swipeRefresh.isRefreshing = false
            },
            onError = { err ->
                swipeRefresh.isRefreshing = false
                Toast.makeText(this, "Sync error: $err", Toast.LENGTH_SHORT).show()
            }
        )

        FirebaseSyncManager.observeCustomTabs(
            onUpdate = { tabs ->
                if (tabs.isNotEmpty()) {
                    val menu = bottomNav.menu
                    menu.clear()
                    tabs.take(5).forEachIndexed { index, tab ->
                        val itemId = when (index) {
                            0 -> R.id.nav_home
                            1 -> R.id.nav_saved
                            2 -> R.id.nav_inquiries
                            3 -> R.id.nav_profile
                            else -> View.generateViewId()
                        }
                        menu.add(Menu.NONE, itemId, index, tab.title)
                    }
                }
            },
            onError = { /* keep default tabs */ }
        )
    }

    private class PropertyAdapter(
        private var items: List<PropertyItem>,
        private val onClick: (PropertyItem) -> Unit
    ) : RecyclerView.Adapter<PropertyAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(android.R.id.text1)
            val subtitle: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.title.text = if (item.price.isNotBlank()) {
                "${item.title} (${item.price})"
            } else {
                item.title
            }
            holder.subtitle.text = listOf(item.location, item.type)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size

        fun updateItems(newItems: List<PropertyItem>) {
            items = newItems
            notifyDataSetChanged()
        }
    }
}

package com.mrshadow.bootextractor.data

import android.content.Context
import com.mrshadow.bootextractor.model.ToolApp
import org.json.JSONArray

class ToolsRepository(private val context: Context) {

    fun loadTools(): List<ToolApp> {
        return try {
            val jsonString = context.assets.open("apps.json").bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<ToolApp>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    ToolApp(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        categoryEn = obj.getString("categoryEn"),
                        categoryBn = obj.getString("categoryBn"),
                        version = obj.getString("version"),
                        developer = obj.getString("developer"),
                        descriptionEn = obj.getString("descriptionEn"),
                        descriptionBn = obj.getString("descriptionBn"),
                        downloadUrl = obj.getString("downloadUrl")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}

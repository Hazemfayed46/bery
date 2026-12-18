package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BoardsResponseDto(
  @Json(name = "boards") val boards: List<BoardDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BoardDto(
  @Json(name = "board") val code: String,
  @Json(name = "title") val title: String,
  @Json(name = "ws_board") val wsBoard: Int = 0,
  @Json(name = "per_page") val perPage: Int = 15,
  @Json(name = "pages") val pages: Int = 10,
  @Json(name = "meta_description") val metaDescription: String? = null,
)

@JsonClass(generateAdapter = true)
data class CatalogPageDto(
  @Json(name = "page") val page: Int,
  @Json(name = "threads") val threads: List<PostDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ThreadResponseDto(
  @Json(name = "posts") val posts: List<PostDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PostDto(
  @Json(name = "no") val no: Long,
  @Json(name = "resto") val resto: Long = 0L,
  @Json(name = "sticky") val sticky: Int = 0,
  @Json(name = "closed") val closed: Int = 0,
  @Json(name = "now") val now: String = "",
  @Json(name = "name") val name: String? = "Anonymous",
  @Json(name = "trip") val trip: String? = null,
  @Json(name = "id") val posterId: String? = null,
  @Json(name = "capcode") val capcode: String? = null,
  @Json(name = "country") val country: String? = null,
  @Json(name = "country_name") val countryName: String? = null,
  @Json(name = "sub") val sub: String? = null,
  @Json(name = "com") val com: String? = null,
  @Json(name = "filename") val filename: String? = null,
  @Json(name = "ext") val ext: String? = null,
  @Json(name = "w") val width: Int = 0,
  @Json(name = "h") val height: Int = 0,
  @Json(name = "tn_w") val tnWidth: Int = 0,
  @Json(name = "tn_h") val tnHeight: Int = 0,
  @Json(name = "tim") val tim: Long? = null,
  @Json(name = "time") val timeSeconds: Long = 0L,
  @Json(name = "fsize") val fileSize: Long = 0L,
  @Json(name = "replies") val replies: Int = 0,
  @Json(name = "images") val images: Int = 0,
  @Json(name = "bumplimit") val bumpLimit: Int = 0,
  @Json(name = "imagelimit") val imageLimit: Int = 0,
)

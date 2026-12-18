package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface ChanApiService {
  @GET("boards.json")
  suspend fun getBoards(): BoardsResponseDto

  @GET("{board}/catalog.json")
  suspend fun getCatalog(@Path("board") board: String): List<CatalogPageDto>

  @GET("{board}/thread/{threadId}.json")
  suspend fun getThread(
    @Path("board") board: String,
    @Path("threadId") threadId: Long,
  ): ThreadResponseDto
}

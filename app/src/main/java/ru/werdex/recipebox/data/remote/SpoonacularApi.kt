package ru.werdex.recipebox.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import ru.werdex.recipebox.data.remote.dto.RecipeDto
import ru.werdex.recipebox.data.remote.dto.RecipeSearchResponseDto

interface SpoonacularApi {

    @GET("recipes/complexSearch")
    suspend fun searchRecipes(
        @Query("query") query: String? = null,
        @Query("intolerances") intolerances: String? = null,
        @Query("includeIngredients") includeIngredients: String? = null,
        @Query("type") type: String? = null,
        @Query("maxReadyTime") maxReadyTime: Int? = null,
        @Query("number") number: Int = 20,
        @Query("addRecipeInformation") addRecipeInformation: Boolean = true
    ): RecipeSearchResponseDto

    @GET("recipes/{id}/information")
    suspend fun getRecipeById(
        @Path("id") id: Int
    ): RecipeDto
}
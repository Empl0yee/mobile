package com.example.dorm.data.server

import java.io.IOException

class ApiException(val status: Int, val serverMessage: String) : IOException("HTTP $status: $serverMessage")

internal fun friendlyServerError(e: Exception, language: String, signIn: Boolean = false): String {
    fun msg(en: String, pl: String) = if (language == "pl") pl else en
    if (e !is ApiException) return if (e is IOException)
        msg("Could not connect. Please try again.", "Brak połączenia. Spróbuj ponownie.")
    else msg("Something went wrong. Please try again.", "Coś poszło nie tak. Spróbuj ponownie.")
    val detail = e.serverMessage.lowercase(java.util.Locale.ROOT)
    return when {
        e.status == 401 -> if (signIn) msg("Check your email and password.", "Sprawdź adres e-mail i hasło.")
            else msg("Your session has expired. Sign in again.", "Sesja wygasła. Zaloguj się ponownie.")
        "room assignment" in detail -> msg("A room must be assigned to your account.", "Do konta musi być przypisany pokój.")
        "not working" in detail -> msg("This washing machine is out of service.", "Ta pralka jest nieczynna.")
        "already booked" in detail || "booked by another" in detail -> msg("This time is no longer available.", "Ten termin nie jest już dostępny.")
        "capacity" in detail -> msg("This room is full. Choose another room.", "Ten pokój jest pełny. Wybierz inny pokój.")
        "email is already" in detail -> msg("An account with this email already exists.", "Konto z tym adresem e-mail już istnieje.")
        "future bookings" in detail -> msg("Slot duration cannot be changed while future reservations exist.", "Nie można zmienić długości terminu, gdy istnieją przyszłe rezerwacje.")
        "in the past" in detail -> msg("This time has already passed.", "Ten termin już minął.")
        e.status == 403 -> msg("You do not have permission for this action.", "Nie masz uprawnień do tej operacji.")
        e.status == 404 -> msg("The selected item is no longer available or does not exist.", "Wybrany element jest niedostępny lub nie istnieje.")
        e.status == 409 -> msg("This change is no longer possible. Check the current data.", "Ta zmiana nie jest już możliwa. Sprawdź aktualne dane.")
        e.status == 400 || e.status == 422 -> msg("Please check the entered information.", "Sprawdź wprowadzone dane.")
        e.status >= 500 -> msg("The service is temporarily unavailable.", "Usługa jest chwilowo niedostępna.")
        else -> msg("The request could not be completed.", "Nie udało się wykonać operacji.")
    }
}

package de.rogallab.mobile.ui.people.list

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.ui.people.list.comp.PeopleScreen
import de.rogallab.mobile.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SwipeCourseTest {
   @get:Rule val compose = createComposeRule()

   private val _person = Person(firstName = "Ada", lastName = "Lovelace", id = "person-1")
   private val _intents = mutableListOf<PeopleIntent>()

   @Test
   fun swipeRightRequestsUpdateForTheSelectedPerson() {
      showPeople()
      compose.onNodeWithText(_person.fullName).performTouchInput { swipeRight() }

      compose.runOnIdle {
         assertEquals(listOf(PeopleIntent.Update(_person.id)), _intents)
      }
   }

   @Test
   fun swipeLeftRequestsRemovalForTheSelectedPerson() {
      showPeople()
      compose.onNodeWithText(_person.fullName).performTouchInput { swipeLeft() }

      compose.runOnIdle {
         assertEquals(listOf(PeopleIntent.Remove(_person.id)), _intents)
      }
   }

   private fun showPeople() {
      compose.setContent {
         AppTheme {
            PeopleScreen(
               state = PeopleUiState(people = listOf(_person)),
               onRetry = {},
               onRestoreHandled = {},
               onUpdate = { _intents += PeopleIntent.Update(it) },
               onRemove = { _intents += PeopleIntent.Remove(it) },
               modifier = Modifier.fillMaxSize(),
            )
         }
      }
   }
}

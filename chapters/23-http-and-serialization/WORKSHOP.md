# Workshop 23 Rescue the study feed

Your shared client can fetch a lesson, but its caller loses information when a server responds with a maintenance page. Repair `fetchStudyFeed`, the function that decides what `StudyFeedClient.load()` returns after it receives a response. Start with the [lesson](LESSON.md).

## 1. Send your first request

Start in the repository’s **`mobile` directory**, with JDK 17 and Android SDK Platform 36 configured. Its wrapper uses Gradle 8.14.3. The exercise pairs Kotlin 2.2.21 with Ktor 3.3.3. The first build may download libraries. The feed tests use Ktor’s `MockEngine`, so you can run them without an emulator, server, or API key. [Mobile setup](../../mobile/README.md)

```sh
./gradlew :shared:preparePractice
```

Open **`shared/src/practice/commonMain/kotlin/StudyFeedClient.kt`**, your editable copy. Read the [common tests](../../mobile/shared/src/commonTest/kotlin/StudyFeedClientTest.kt) and find a handler that returns a response. Before running the tests, predict the starter's result for each of these exchanges.

| What the engine returns | What the caller needs to know |
| --- | --- |
| Status 200 and `{"lessons":[]}` as JSON | The feed loaded and has zero lessons. |
| Status 503 and the same `{"lessons":[]}` body | The server replied with status 503. |
| Status 200 and a lesson titled `"  Loops  "` with 12 minutes | The lesson shown to the reader should be titled `"Loops"`. |

```sh
./gradlew :shared:testAndroidHostTest --tests 'workshop.studylab.shared.StudyFeedClientTest'
```

On the fresh starter, six tests pass and three fail. Open `shared/build/practice/reports/tests/testAndroidHostTest/index.html`. In `checksStatusBeforeReadingTheBody`, what result did the starter produce for 503? Look at `requestsJsonAndMapsLessonsInOrder` too. Did it fail while checking the request or while comparing the lesson titles? The third failure, `rejectsTheWholeFeedWhenAnyLessonIsInvalid`, exercises a bad row following a good one. A dependency or SDK failure happens before those comparisons. [Tracked starter](../../mobile/shared/src/starter/commonMain/kotlin/StudyFeedClient.kt)

## 2. Repair the response path

Work in `fetchStudyFeed` in your practice file. Keep the supplied GET request. Use the tests as a contract for the response.

1. Read the response status. This feed promises a JSON envelope only for `200 OK`. For another status, return `HttpError` with the status code even if the body happens to look like a valid feed.
2. Decode the envelope with the supplied `body<StudyFeedDto>()` call. Keep its entries in response order. A successful empty collection yields `Content(emptyList())`. The supplied JSON configuration already tolerates extra fields so an additive server change can reach older apps.
3. Map each DTO into a `StudyLesson`. Keep the ID, trim the title, and keep the positive duration. A blank ID, blank trimmed title, or duration below one makes the whole feed `InvalidData`. Malformed JSON and missing required fields have the same outcome. Publishing a partial list would hide the damaged row.

Rerun the Android command. When all nine tests pass, trace one success and one failure. At which step does your client have enough information to return for each? [Progressive hints](HINTS.md)

Then follow a simulated timeout into the supplied `StudyFeedClient.load()`. Find the branch that distinguishes a timeout from other I/O failures and the line that checks whether the calling coroutine is still active. Which parts of this path can run before Kotlin receives any HTTP status? [Client and error handling](../../mobile/shared/src/commonMain/kotlin/StudyHttpClient.kt)

## 3. Try the Apple target

The Android host run completes the core mission. To run your repair on Apple, use an Apple silicon Mac with full Xcode and an installed iOS simulator. The exercise was checked with Xcode 27.0 and the iOS 26.5 simulator. Select the simulator and set `study_simulator` to its UDID in the same shell. [Chapter 19 simulator setup](../19-project-and-build-model/WORKSHOP.md)

On a fresh starter the Chapter 19 label lives under `shared/src/practice/androidMain/kotlin/`. The simulator compiles every common test before filtering, including one that calls `studyLabel`. If your label is still Android-only, complete Chapter 19’s move of the existing file to `shared/src/practice/commonMain/kotlin/`. Check the destination first to preserve earlier work. For a reference run from a fresh copy, use the separate command in the [worked solution](SOLUTION.md).

```sh
./gradlew :shared:iosSimulatorArm64Test --device "$study_simulator" --tests 'workshop.studylab.shared.StudyFeedClientTest'
```

Find the same HTTP or mapping case in both target reports. The simulator report is under `shared/build/practice/reports/tests/iosSimulatorArm64Test/`. Explain which code chose the HTTP status and which code interpreted it.

## 4. Revisit an empty response

**Changed request.** The server team wants a `204 No Content` reply to mean “no lessons today.” With the current contract, predict the result for status 204 and an empty body. Sketch a new test for the changed contract. Where would the new decision belong? What should still happen for status 200 with an empty body?

**Interview prompt.** A teammate offers a fake that directly returns a list of `StudyLesson` objects. Which defect in this exercise would that fake be unable to reveal? Name one behavior the mock engine checks and one property of a real network connection that still needs separate evidence.

[Compare with the worked solution](SOLUTION.md)

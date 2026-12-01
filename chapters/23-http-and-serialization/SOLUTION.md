# Chapter 23 Worked solution

Suppose the server is down for maintenance and sends status 503 with the body `{"lessons":[]}`. A client that decodes every response can turn that into a successful empty feed. The worked client inspects the status first and returns `HttpError(503)`. Change only the status to 200 and the body now means `Content(emptyList())`. [Reference client](../../mobile/shared/src/solution/commonMain/kotlin/StudyFeedClient.kt)

The supplied Ktor configuration sets `expectSuccess = false` so the feed can inspect an HTTP error directly. It also turns off automatic redirects. Both choices let the feed decide what to do with the original status.

## Trace a successful row

For the lesson in the [lesson example](LESSON.md), the JSON converter reads `estimated_minutes` as 12. The mapper keeps ID `"k1"`, trims `"  Loops  "` to `"Loops"`, and constructs `StudyLesson("k1", "Loops", 12)`. Readers see the app's field names and title convention. An extra field in the server response can be safely ignored, while a missing required field stops decoding.

The mapper also checks that the ID and trimmed title are nonblank and the minutes are positive. A bad row makes the whole feed invalid, even after a good first row. A zero-length list succeeds because every row in it satisfied the contract. Keeping these outcomes distinct lets an empty-state screen tell the truth.

## Trace a call that never finishes

| Event | Observable outcome |
| --- | --- |
| A request exceeds its configured deadline. | The caller receives `TimedOut`. |
| The engine reports an I/O error. | The caller receives `Unavailable`. |
| A response arrives but its JSON cannot be read as the required feed. | The caller receives `InvalidData`. |
| The calling coroutine is cancelled. | Cancellation propagates to the caller. |

The shared `load()` function translates conversion failures and I/O exceptions into the outcomes above. A cancellation exception can pass through the function. Just before returning a result, `ensureActive()` checks that the current job still wants it. That last check matters if cancellation overlaps a transport failure. [Client and error handling](../../mobile/shared/src/commonMain/kotlin/StudyHttpClient.kt)

In `loadsAgainAfterATransportFailure`, a first call throws an I/O exception and the second call returns an empty JSON feed. The caller explicitly invokes `load()` twice. In the deadline test the engine inspects the configured limit and throws timeout exceptions immediately. A separate test cancels an in-flight caller once the engine reports that the request has arrived. [Common tests](../../mobile/shared/src/commonTest/kotlin/StudyFeedClientTest.kt)

A fake that supplies domain objects skips the HTTP method and URL, status, media type, decoding, and mapping. A test can therefore pass with that fake even when a misspelled wire key prevents any real JSON lesson from loading. With `MockEngine`, the test can inspect the outgoing request and return literal JSON to Ktor. Device connectivity and the behavior of a deployed server need their own checks.

## Run the independent reference

From **`mobile`**, run the reference against the same test class. On an Apple silicon Mac, use the simulator UDID selected in the workshop. The `sharedReference` property selects the tracked solution and lets you run the simulator reference while your Chapter 19 label is still in its starter location.

```sh
./gradlew -PsharedReference :shared:testAndroidHostTest --tests 'workshop.studylab.shared.StudyFeedClientTest'
./gradlew -PsharedReference :shared:iosSimulatorArm64Test --device "$study_simulator" --tests 'workshop.studylab.shared.StudyFeedClientTest'
```

Expect all nine feed tests to pass on each target. Find the HTML reports in `shared/build/reference/reports/tests/` under the corresponding task names.

## Revisit the 204 proposal

Under the current contract 204 yields `HttpError(204)`. For the proposed contract, move the 204 fixture out of the HTTP-error test. Give it its own test with an empty body and assert `Content(emptyList())`. Handle that status before the existing 200-body decoder. Keep the test where 200 carries `Content-Type: application/json` and zero body bytes. That input still fails because the decoder expects an envelope. The two tests document exactly which server response changed meaning.

Chapter 24 will introduce SQL and persistence. Where could the app keep the last successful feed so it can show yesterday's lessons after a failed refresh? [Course roadmap](../../docs/CURRICULUM.md)

[Return to the workshop](WORKSHOP.md) · [Back to the course](../../README.md)

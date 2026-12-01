# Chapter 23 Progressive hints

<details>
<summary>1. Which clue is already available?</summary>

Trace a 503 reply twice, first with the body `{"lessons":[]}`, then with an HTML maintenance page. What single piece of information should send both replies down the same branch? What would change if you tried to decode first?

</details>

<details>
<summary>2. What constitutes one usable row?</summary>

Take a title that contains only spaces and apply `trim()` on paper. Check the resulting title, the original ID, and both sides of the duration boundary (0 and 1). Decide what the caller should receive if a good row precedes a bad one. A valid empty input still needs a way to succeed.

</details>

<details>
<summary>3. How can one bad row stop the whole mapping?</summary>

You can build a list in a loop, or keep the starter's `map`. Kotlin’s `map` is inline, so a plain `return` inside its lambda can exit the enclosing `fetchStudyFeed` function. On the successful path, create a domain lesson using the title you checked. The supplied outer `load()` already handles conversion errors and transport failures.

</details>

[Return to the workshop](WORKSHOP.md)

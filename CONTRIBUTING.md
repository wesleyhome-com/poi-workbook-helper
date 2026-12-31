# Contributing

Bug reports, ideas and pull requests are welcome. The maintainer decides what goes into the library.

## Before you start

- **Bugs, typos and open issues:** go ahead. You need no permission. A short comment on the issue avoids that two people do the same work.
- **A new feature or a change to the API without an issue:** open an issue first. Otherwise you may write something that does not fit the library.

## What a pull request needs

- **It solves the whole issue.** If it says `Closes #12`, nothing of issue 12 is left to do. The same code can be in more than one place, so look for
  the others. If you solve only a part, say so and leave out `Closes`.
- **One change.** Leave out unrelated cleanups and formatting.
- **You ran the build.** `./gradlew build` passes on your computer, with JDK 17 or later. CI for outside contributors waits for a maintainer, so it
  does not replace this.
- **Tests.** They fail without your change. New features also get an example in `examples`.
- **An entry in [CHANGELOG.md](CHANGELOG.md)** under `[Unreleased]`, with what changes for users of the library. Anything that can break their code or change
  correct workbooks goes under **Upgrade notes**.

The maintainer adds the labels. The [README](README.md#building) has more about the build and the [mutation tests](README.md#mutation-tests), which CI also runs.

## AI tools

You may use them. Say so in the pull request, and which parts they wrote. You are responsible for the change as if you had written it yourself:

- You have read all of it, and can explain it.
- You ran the build yourself or had the tool run it, and report the real result.
- You answer the review.

Pull requests that nobody has read or tested, such as those that a bot opens in many projects, can be closed without a review.

## Review

A review says what has to change before the pull request can be merged. If you see a better way, say so. If there is no answer for two weeks, the
maintainer may finish the change or close the pull request.

## License

The library is under the [Apache License 2.0](LICENSE). By opening a pull request, you confirm that you may contribute the change, and that it comes
under the same license. There is no separate agreement to sign.

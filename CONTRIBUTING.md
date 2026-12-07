## Project goal and structure

Try to keep in mind the goals of Discofi. This is a client made for old Java devices, so avoid using any functionality that is not available in J2ME CLDC 1.0 and MIDP 2.0. Functionality related to any clients for newer Java-based platforms (e.g. Android) should be implemented by those clients separately outside of this repo.

Ideally, everything in the `core` package should be self-contained and should not rely on Discofi classes outside the `core` package or any system classes outside of CLDC 1.0.

For example for models, their imports should generally be kept to `java.util` containers, NNJSON, and other models, and any outside data should be supplied as parameters.

## Testing

All contributed code must be human-reviewed and should compile successfully. The compiled app, especially the added or modified feature(s), should then be tested, ideally on a real J2ME device.

Emulators may lack some nuances of real devices, such as performance limitations and JVM-specific quirks, but they can be used during development, especially if a real device is not available. You may also consider using device simulators included with manufacturers' SDKs.

## AI usage

Discofi is a passion project and we value human involvement in the development process. AI-generated code is discouraged and should be used with caution.

All comments in issues and pull requests must be written without AI, with the allowed exception of language translators.

Contributions marked as "co-authored" by Claude or other AI agents will not be accepted. Such contributions may be accepted if they are recommitted and resubmitted without this "co-authored" tag.

A good rule of thumb is the AI usage policy from the [pmb887x-emu](https://github.com/siemens-mobile-hacks/pmb887x-emu) project:

> We are not against AI. We are against vibe coding, AI slop, and attempts to offload engineering work to a model. This project prioritizes quality, not development speed or results at any cost.
> 
> 1. **Do not use AI-generated text in human-to-human communication.**
> 
>    Write comments, discussions, PR descriptions, and responses to reviewers yourself.
> 
> 2. **Do not let AI submit PRs or commits.**
> 
>    The author must always be a human who has personally reviewed the changes and takes responsibility for them.
> 
> 4. **Do not submit code primarily designed or written by AI.**
> 
>    Architecture, algorithms, code organization, and the final implementation must be decided by a human. AI may only be used as an auxiliary tool.
> 
> 6. **You must understand all the code you submit.**
> 
>    You must be able to explain every change, justify your decisions, and fix any problems yourself. If you do not understand the code, open a feature request instead of a PR.
> 
> 8. **Code must be simple, clear, and tested.**
> 
>    Follow KISS, the project's coding style, and its existing architecture. Do not introduce unnecessary abstractions, dependencies, or untested changes.
> 
> AI slop PRs will be closed without review.
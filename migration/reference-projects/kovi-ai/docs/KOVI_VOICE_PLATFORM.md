# KOVI Voice Platform

Voice is a first-class interaction channel for KOVI.

## Target flow

Microphone -> speech-to-text -> KOVI session -> governed tools/agents -> response generation -> text-to-speech.

## Requirements

- authenticated voice sessions
- workspace/project context
- streaming where supported
- interruption/cancellation
- transcript controls
- privacy/retention controls
- explicit tool permissions
- confirmation before high-impact actions
- audio/transcript audit policy
- provider abstraction so speech services can be changed independently

Voice must not bypass the same authorization and project isolation applied to text interaction.

## Product experience

A user should be able to say things such as:
- inspect this project
- explain this error
- build this feature
- create a landing page
- review the deployment
- show what changed
- prepare the next release

The system converts natural language into governed plans and tool actions rather than giving the voice channel special authority.

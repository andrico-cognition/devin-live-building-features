# Demo Guide: Building features with Devin

Use one Orders Desk ticket to go from a written request to a reviewed pull request. Devin plans the feature, builds the backend and the page in one session, and tests the result in a browser. Your CI and Devin Review check the change. You decide at two points: the plan and the pull request.

## Before the session

Cover the content below on your own time. The live hour then goes to one real feature, not the basics.

### Async content in Devin University

- [Understand your codebase with DeepWiki](https://learndevin.com/course/cloud-101/lesson/r-deepwiki): see how the code fits together before you ask for a change.
- [Ask Devin: get answers before you delegate](https://learndevin.com/course/cloud-101/lesson/r-ask): the Plan stage of this session starts here.
- [Delegating your first session](https://learndevin.com/course/cloud-101/lesson/r-first-session): start a session and follow the work.
- [How to prompt](https://learndevin.com/course/cloud-102/lesson/r-how-to-prompt): state the goal, the context and the definition of done.
- [One task, one session](https://learndevin.com/course/cloud-103/lesson/r-one-task-one-session): keep each session to one ticket.
- [Devin Review](https://learndevin.com/course/cloud-101/lesson/r-devin-review): the second review on every pull request.

### Prerequisites

- A Devin account in your team's Workspace.
- One small Devin session of your own, finished end to end.
- One real ticket from your backlog in mind: clear scope, about three hours of your own work or less.
- Optional, to follow along live: finish the steps under [Start with the ticket and repo](#start-with-the-ticket-and-repo).

## Start with the ticket and repo

- Connect the demo repo (or your fork) to Devin and wait for the index. Ask Devin needs the index.
- Turn on Devin Review for the repo.
- Read the ticket: DEVINLIVE-1, Discount codes at checkout. The live session starts from DEVINLIVE-1 as a Jira ticket.
- No Jira? Use the fallback: the same ticket lives in the repo as [docs/tickets/DEVINLIVE-1.md](docs/tickets/DEVINLIVE-1.md), so the prompts work with no ticket tracker.
- To start from Jira yourself, create the story below in your own Jira project. The [finale](#finale-start-the-same-workflow-from-jira) uses the story too.
- Check the [local setup](README.md#run-it). The app uses seed data and an in-memory database. No external services or credentials are needed.

### Jira story to copy

- **Issue type:** Story
- **Summary:** Discount codes at checkout

**Description:**

As a support agent, I want to enter a discount code on the order page so the customer pays the discounted price when I place the order. Today staff take the order at full price and refund the difference by hand.

**Acceptance criteria**

Copy the eight acceptance criteria and the code table from [DEVINLIVE-1](docs/tickets/DEVINLIVE-1.md). The short version:

- **AC1 to AC2: API.** `POST /api/orders` accepts an optional `discountCode`. The response and the stored order show `subtotal`, `discountCode`, `discount`, `shipping` and `total`.
- **AC3 to AC5: Rules.** Percentage and fixed-amount codes come off the subtotal. An unknown or expired code rejects the order with HTTP 422 and `DISCOUNT_CODE_INVALID`. Letter case and surrounding spaces do not matter.
- **AC6: Page.** The order page has a discount code field, a discount line in the summary, and an error message for an invalid code.
- **AC7 to AC8: Evidence.** Every new rule has a test, CI passes at or above the coverage thresholds, and `README.md` documents the new fields.

The ticket leaves two product decisions open on purpose. Prompt 1 finds them.

### Reference PR

Review this after writing your own plan if you want to avoid spoilers.

The finished DEVINLIVE-1 pull request is in the [demo repo](https://github.com/andrico-cognition/devin-live-building-features), under Pull requests. It holds the migration, backend, page, tests and a browser recording.

## Prompt 1: Plan the feature and find open decisions

Open Ask Devin on the demo repo or your fork and switch to Plan mode. Devin reads the ticket and the code. Devin writes no code in this step.

```text
Read docs/tickets/DEVINLIVE-1.md and the code the ticket touches. Which files need to change, and which existing code should the change copy? List anything the ticket leaves undecided if the answer changes the build. Propose an implementation plan and say how I check each acceptance criterion. Do not write code.
```

Look for the files involved: `PricingService`, `OrderService`, a new Flyway migration, the React components and the tests on both sides. Look for patterns to copy: `BigDecimal` money, the injected `Clock` for validity dates, and `ApiException` for the invalid-code error. A good plan raises at least two open decisions. Does an order accept more than one code? Is free shipping judged on the subtotal before or after the discount? A £52.15 order with `SAVE5` either keeps free shipping or starts paying £4.99.

**Your decision 1: approve the plan.** Check the plan against the ticket, then answer the open decisions. For the demo: one code per order, and free shipping judged on the subtotal before the discount. A change of direction here costs one sentence. The same change in a pull request costs a rewrite.

## Prompt 2: Build the feature in one session

Start the session from the same Ask Devin conversation. Ask Devin drafts a prompt with the context from the plan. Add your decisions and your definition of done, then step away.

```text
Approved. Build DEVINLIVE-1 to this plan in one session.

Decisions:
- One discount code per order.
- Judge free shipping on the subtotal before the discount.

Follow AGENTS.md. Done means:
1. ./verify.sh passes: all tests, and coverage at or above the thresholds on both sides.
2. You started the app and placed these orders in your browser, with a recording:
   - one with WELCOME10
   - one with SPRING15, the expired code
   - one with " save5 " typed in lower case with spaces around the code
   - one of £52.15 (5 x Loose-leaf breakfast tea and 2 x Paper filters) with SAVE5,
     to check shipping is still free
3. You opened one pull request for DEVINLIVE-1, with commits in review order: migration,
   backend with tests, page with tests, README. The description lists each acceptance
   criterion with the test covering the criterion, and attaches the recording.
4. CI passes on the pull request.

Fix any failure and rerun. Do not lower a threshold or skip a check.
```

Check for one branch and one pull request, with commits in review order so you step through the change layer by layer. `SPRING15` ran from 1 March to 31 May 2026, so the code is expired on any later date. The pull request should hold a new migration (no edited migration), the discount rule in `PricingService` with unit tests, API tests for a valid, unknown, expired and lower-case code, the discount field in `OrderForm`, the discount line in `OrderConfirmation`, and page tests for both. The recording should show all four orders. Both CI jobs should pass with their coverage thresholds unchanged.

## Verify: Devin Review and Auto-Fix

This stage needs no prompt. Devin Review runs on the pull request and lists its findings. With Auto-Fix on, the session behind the pull request acts on each finding: the session fixes the finding, dismisses the finding when no change is needed, or leaves the decision to you.

Auto-Fix is the setting "Automatically fix Devin Review findings". An admin sets the default in Settings > Devin, under Pull requests. You set your own choice in Settings > Preferences, under Devin sessions. With Auto-Fix off, use Fix with Devin on the pull request.

## Your decision 2: Review the PR

Open the pull request in Devin Review. Read the findings Devin left for you before you read the code. Then check the evidence:

- **CI:** both jobs pass, with coverage at or above the thresholds.
- **Criteria:** each acceptance criterion maps to a test, and the test fails when the behaviour breaks.
- **Recording:** the page does what the ticket says, including the rejected order.
- **Conventions:** the change follows `AGENTS.md`. Money stays in `PricingService`, with none in the page.

You approve and merge. Devin's pull request passes through the same branch protection and review rules as yours. For the demo, leave the pull request unmerged so `main` stays clean.

## Finale: Start the same workflow from Jira

Connect Jira to Devin, then start from the story you created instead of a typed prompt. Assign the story to Devin, or mention @Devin in a comment with your two decisions. Devin starts a new session with the story as the task, opens a pull request, posts the test recording there, and reports back on the story. With Confluence connected by your admin, Devin also reads the pages linked from the story for context. See the [Jira integration docs](https://docs.devin.ai/integrations/jira).

The trigger changes how the work starts. The checks, the evidence and the person who approves stay the same.

## Keep going

- **Save what worked.** Ask the finished session to open a second pull request: update `AGENTS.md` with anything missing or wrong, and add a skill for building a feature in this repo.
- **Practice.** Run Prompt 1 and Prompt 2 again and change only the ticket ID. [DEVINLIVE-2: Cancel an order](docs/tickets/DEVINLIVE-2.md) ships behind a feature flag. [DEVINLIVE-3: Delivery instructions](docs/tickets/DEVINLIVE-3.md) needs a schema change. The two tickets do not depend on each other, so run them as two sessions at the same time.
- **Your own codebase.** Pick one real ticket this week. Check for a clear scope, code to copy, a way to verify each criterion, and about three hours of your own work or less. Fix any gap with Prompt 1, then run Prompt 2 with your own check command in place of `./verify.sh`.

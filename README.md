# Quiz Leaderboard System

SRM Internship Assignment — Java backend that polls a quiz validator API, deduplicates events, and submits a correct leaderboard.

---

## Project Structure

```
QuizLeaderboardSystem/
├── pom.xml
└── src/main/java/com/quiz/
    ├── Main.java                        # Entry point
    ├── QuizLeaderboardSystem.java       # Core orchestration logic
    ├── api/
    │   └── QuizApiClient.java          # HTTP client for poll + submit
    └── model/
        ├── Event.java                  # Represents a single round score event
        ├── LeaderboardEntry.java       # Participant + totalScore
        ├── PollResponse.java           # Deserialized poll API response
        └── SubmitResponse.java         # Deserialized submit API response
```

---

## Prerequisites

- Java 11 or higher
- Maven 3.6+

---

## Configuration

Open `Main.java` and update your registration number:

```java
String regNo = "2024CS101"; // ← Replace with your actual reg number
```

---

## Build & Run

```bash
# Clone the repo
git clone https://github.com/your-username/quiz-leaderboard.git
cd quiz-leaderboard

# Build (creates a fat JAR)
mvn clean package

# Run
java -jar target/quiz-leaderboard.jar
```

---

## How It Works

### Flow

```
Poll 0 ──┐
Poll 1   │
Poll 2   │   Collect all events
...      │──► Deduplicate by (roundId + participant)
Poll 9 ──┘         │
                    ▼
             Aggregate scores per participant
                    │
                    ▼
             Sort leaderboard (descending score)
                    │
                    ▼
             Submit once → Validate response
```

### Deduplication Strategy

Each event is uniquely identified by the composite key:

```
deduplicationKey = roundId + ":" + participant
```

If the same `(roundId, participant)` pair appears in a later poll, it is **silently ignored**. This prevents double-counting in distributed/idempotent API scenarios.

### Example

| Poll | Event              | Action  |
|------|--------------------|---------|
| 0    | R1 + Alice = 10    | ✓ Added |
| 2    | R1 + Bob   = 20    | ✓ Added |
| 5    | R1 + Alice = 10    | ⚠ Duplicate — ignored |

Final: Alice = 10, Bob = 20 ✅

---

## API Details

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/quiz/messages?regNo=&poll=` | GET | Fetch events for poll index 0–9 |
| `/quiz/submit` | POST | Submit final leaderboard |

Base URL: `https://devapigw.vidalhealthtpa.com/srm-quiz-task`

---

## Sample Output

```
========================================
  Quiz Leaderboard System Starting
  Registration No: 2024CS101
========================================

[Poll 0] GET https://...?regNo=2024CS101&poll=0
[Poll 0] Response Code: 200
  ✓ Added: Event{roundId='R1', participant='Alice', score=10}
  ✓ Added: Event{roundId='R1', participant='Bob', score=20}
  [Waiting 5 seconds before next poll...]

...

========================================
  LEADERBOARD
========================================
  #1  Bob                  120 pts
  #2  Alice                100 pts
----------------------------------------
  Total Score (all users): 220
========================================

Submitting leaderboard...

========================================
  SUBMISSION RESULT
========================================
  Correct:          true
  Idempotent:       true
  Submitted Total:  220
  Expected Total:   220
  Message:          Correct!
========================================

✅ SUCCESS! Leaderboard is correct.
```

---

## Dependencies

- [`org.json`](https://github.com/stleary/JSON-java) — lightweight JSON parsing (no Spring, no Jackson)

---

## Author

Your Name — SRM Internship Assignment 2024

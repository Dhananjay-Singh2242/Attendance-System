// Keys match the backend's DayStatus enum
export const DAY_STATUS = {
  WORKING: { label: "Working", tone: "blue" },
  CHECKED_OUT: { label: "Checked out", tone: "grey" },
  NOT_IN: { label: "Not in yet", tone: "grey" },
  PRESENT: { label: "Present", tone: "green" },
  HALF_DAY: { label: "Half day", tone: "amber" },
  ABSENT: { label: "Absent", tone: "red" },
  ON_LEAVE: { label: "On leave", tone: "teal" },
  MISSED_CHECKOUT: { label: "Missed check-out", tone: "purple" },
};

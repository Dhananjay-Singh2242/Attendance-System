// Keys match the backend enums
export const LEAVE_TYPES = { CASUAL: "Casual leave", SICK: "Sick leave", UNPAID: "Unpaid leave" };

export const REQUEST_STATUS = {
  PENDING: { label: "Waiting", tone: "blue" },
  APPROVED: { label: "Approved", tone: "green" },
  REJECTED: { label: "Rejected", tone: "red" },
  CANCELLED: { label: "Cancelled", tone: "grey" },
};

export const countDays = (days) => `${days} ${days === 1 ? "day" : "days"}`;

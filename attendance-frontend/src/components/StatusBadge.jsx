import { DAY_STATUS } from "../utils/dayStatus";

const StatusBadge = ({ status }) => {
  const { label, tone } = DAY_STATUS[status];
  return <span className={`badge tone-${tone}`}>{label}</span>;
};

export default StatusBadge;

import { Link, useParams } from "react-router-dom";
import MonthAttendance from "../../components/MonthAttendance";

const AdminEmployeeDetail = () => {
  const { id } = useParams();

  return (
    <MonthAttendance
      key={id}
      endpoint={`/api/admin/users/${id}/attendance`}
      renderHeader={(data) => (
        <div className="page-head">
          <div>
            <Link to="/admin/employees">Employees</Link>
            <h1>{data ? data.name || data.email : "Employee"}</h1>
            {data && <p className="muted">{data.email}</p>}
          </div>
        </div>
      )}
    />
  );
};

export default AdminEmployeeDetail;

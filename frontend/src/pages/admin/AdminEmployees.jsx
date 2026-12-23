import { useCallback, useState } from "react";
import { Link } from "react-router-dom";
import { LuPencil, LuPlus, LuTrash2 } from "react-icons/lu";
import api from "../../api/apiClient";
import FormDialog from "../../components/FormDialog";
import LoadState from "../../components/LoadState";
import Pagination from "../../components/Pagination";
import SearchField from "../../components/SearchField";
import useApi from "../../hooks/useApi";

const AdminEmployees = ({ keycloak }) => {
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [dialog, setDialog] = useState(null); // { type: "add" | "edit" | "delete", user }
  const { data, error, loading, reload } = useApi(
    search ? `/api/admin/users/search?keyword=${encodeURIComponent(search)}` : `/api/admin/all-users?page=${page}&size=20`
  );

  const onSearch = useCallback((text) => {
    setSearch(text);
    setPage(0);
  }, []);
  const close = () => setDialog(null);
  const done = () => {
    close();
    reload();
  };

  // Searching returns a plain list, browsing returns a page
  const users = Array.isArray(data) ? data : data?.content ?? [];

  return (
    <>
      <div className="page-head">
        <h1>Employees</h1>
        <button type="button" className="btn btn-primary" onClick={() => setDialog({ type: "add" })}>
          <LuPlus aria-hidden="true" />
          Add employee
        </button>
      </div>
      <div className="filters">
        <SearchField value={search} onSearch={onSearch} label="Search name or email" />
      </div>

      {(error || !data) && <LoadState error={error} onRetry={reload} />}
      {data && !error && (
        <>
          <div className="table-wrap" aria-busy={loading}>
            <table>
              <thead>
                <tr><th>Name</th><th>Role</th><th><span className="sr-only">Actions</span></th></tr>
              </thead>
              <tbody>
                {users.map((user) => {
                  const name = user.name || user.email;
                  const isEmployee = user.role.includes("ROLE_USER");
                  const isSelf = user.email === keycloak.tokenParsed.email;
                  return (
                    <tr key={user.id}>
                      <td>
                        {isEmployee ? <Link to={`/admin/employees/${user.id}`}>{name}</Link> : name}
                        <span className="cell-sub">{user.email}</span>
                      </td>
                      <td>{isEmployee ? "Employee" : "Admin"}</td>
                      <td className="row-actions">
                        <button type="button" className="btn btn-icon" aria-label={`Edit ${name}`} onClick={() => setDialog({ type: "edit", user })}>
                          <LuPencil aria-hidden="true" />
                        </button>
                        {!isSelf && (
                          <button type="button" className="btn btn-icon" aria-label={`Delete ${name}`} onClick={() => setDialog({ type: "delete", user })}>
                            <LuTrash2 aria-hidden="true" />
                          </button>
                        )}
                      </td>
                    </tr>
                  );
                })}
                {users.length === 0 && (
                  <tr><td colSpan="3" className="empty">{search ? `No one matches "${search}".` : "No employees yet."}</td></tr>
                )}
              </tbody>
            </table>
          </div>
          {!search && <Pagination page={page} totalPages={data.totalPages ?? 1} loading={loading} onChange={setPage} />}
        </>
      )}

      {dialog?.type === "add" && (
        <FormDialog
          title="Add employee"
          submitLabel="Add employee"
          onClose={close}
          onSubmit={async (values) => {
            await api.post("/api/admin/register", { ...values, username: values.email });
            done();
          }}
        >
          <div className="field-row">
            <label>First name<input name="firstName" required autoComplete="off" /></label>
            <label>Last name<input name="lastName" autoComplete="off" /></label>
          </div>
          <label>Email<input type="email" name="email" required autoComplete="off" /></label>
          <label>
            Password
            <input type="password" name="password" required minLength={8} autoComplete="new-password" aria-describedby="password-hint" />
            <span id="password-hint" className="hint">At least 8 characters. Share it with the employee so they can sign in.</span>
          </label>
        </FormDialog>
      )}

      {dialog?.type === "edit" && (
        <FormDialog
          title="Edit name"
          submitLabel="Save"
          onClose={close}
          onSubmit={async (values) => {
            await api.patch(`/api/admin/update/${dialog.user.id}`, values);
            done();
          }}
        >
          <label>Name<input name="name" defaultValue={dialog.user.name ?? ""} required autoComplete="off" /></label>
        </FormDialog>
      )}

      {dialog?.type === "delete" && (
        <FormDialog
          title={`Delete ${dialog.user.name || dialog.user.email}?`}
          submitLabel="Delete account"
          danger
          onClose={close}
          onSubmit={async () => {
            await api.delete(`/api/admin/delete/${dialog.user.id}`);
            done();
          }}
        >
          <p>They will no longer be able to sign in. Their past attendance stays on record. This can't be undone.</p>
        </FormDialog>
      )}
    </>
  );
};

export default AdminEmployees;

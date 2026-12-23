import { useState } from "react";
import { LuDownload } from "react-icons/lu";
import logger from "../utils/logger";
import { download } from "../utils/download";

const DownloadButton = ({ url, fileName, disabled }) => {
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const start = async () => {
    setBusy(true);
    setFailed(false);
    try {
      await download(url, fileName);
    } catch (err) {
      logger.warn("Download failed", { error: err });
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="download">
      {failed && <span className="field-error" role="alert">Download failed. Try again.</span>}
      <button type="button" className="btn" disabled={busy || disabled} onClick={start}>
        <LuDownload aria-hidden="true" />
        Download CSV
      </button>
    </div>
  );
};

export default DownloadButton;

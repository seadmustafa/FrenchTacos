import { useState } from 'react'
import { CustomerDialog } from './CustomersPage'
import { AccessLogPanel, DeletionRequests } from './PrivacyPanels'

export function PrivacyPage() {
  const [openId, setOpenId] = useState<string | null>(null)
  return (
    <>
      <header className="owner-header"><div>
        <h1 className="display">Privatësia</h1>
        <p className="muted">Kërkesat që arrijnë afatin 30-ditor fshihen vetë çdo natë në orën 03:00.</p>
      </div></header>
      <div className="owner-grid privacy">
        <div className="side-stack"><DeletionRequests onOpen={setOpenId} showEmpty /></div>
        <AccessLogPanel limit={100} />
      </div>
      {openId && <CustomerDialog id={openId} onClose={() => setOpenId(null)} />}
    </>
  )
}

import {Box, Container, Tab, Tabs, Typography} from "@mui/material"
import {SyntheticEvent, useState} from "react";
import {TabPanel} from "../../components/TabPanel";
import {AllTable} from "../../components/PeopleTable/AllTable";
import {InvitationsTable} from "../../components/PeopleTable/InvitationsTable";
import {OutcomeInvitationsTable} from "../../components/PeopleTable/OutcomeInvitationsTable";
import {FriendsTable} from "../../components/PeopleTable/FriendsTable";

export const PeoplePage = () => {

    const [tabValue, setTabValue] = useState("friends");
    const handleChangeTab = (_event: SyntheticEvent<Element, Event>, value: string) => {
        setTabValue(value);
    }

    const resolveTab = () => {
        switch (tabValue) {
            case "all":
                return (
                    <TabPanel value="all">
                        <AllTable/>
                    </TabPanel>
                );
            case "income":
                return (
                    <TabPanel value="income">
                        <InvitationsTable/>
                    </TabPanel>
                );
            case "outcome":
                return (
                    <TabPanel value="outcome">
                        <OutcomeInvitationsTable/>
                    </TabPanel>
                );
            case "friends":
                return (
                    <TabPanel value="friends">
                        <FriendsTable/>
                    </TabPanel>
                );
        }
    }

    // only the selected tab's panel is rendered, so only that tab may point at it
    const tabA11yProps = (value: string) => ({
        id: `simple-tab-${value}`,
        "aria-controls": tabValue === value ? `simple-tabpanel-${value}` : undefined,
    });

    return (
        <Container maxWidth="lg" data-test-id="people-page" sx={{pb: 6}}>
            <Typography variant="h4" component="h2" sx={{mb: 2}}>
                People
            </Typography>
            <Box sx={{width: '100%', borderBottom: 1, borderColor: "divider", mb: 3}}>
                <Tabs
                    value={tabValue}
                    onChange={handleChangeTab}
                    aria-label="People tabs"
                    variant="scrollable"
                    allowScrollButtonsMobile
                >
                    <Tab label="Friends" value="friends" {...tabA11yProps("friends")}/>
                    <Tab label="All People" value="all" {...tabA11yProps("all")}/>
                    <Tab label="Outcome invitations" value="outcome" {...tabA11yProps("outcome")}/>
                    <Tab label="Income invitations" value="income" {...tabA11yProps("income")}/>
                </Tabs>
            </Box>
            {
                resolveTab()
            }
        </Container>
    )
}
